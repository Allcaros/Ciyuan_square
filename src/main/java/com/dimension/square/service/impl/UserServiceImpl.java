package com.dimension.square.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dimension.square.common.BizException;
import com.dimension.square.common.ResultCode;
import com.dimension.square.dto.FavoriteReq;
import com.dimension.square.dto.FootprintReq;
import com.dimension.square.dto.InterestReq;
import com.dimension.square.dto.UserInfoUpdateReq;
import com.dimension.square.dto.UserLoginReq;
import com.dimension.square.dto.UserRegisterReq;
import com.dimension.square.entity.User;
import com.dimension.square.entity.UserActivitySignup;
import com.dimension.square.entity.UserFavorite;
import com.dimension.square.entity.UserFootprint;
import com.dimension.square.entity.UserIpTag;
import com.dimension.square.mapper.UserActivitySignupMapper;
import com.dimension.square.mapper.UserFavoriteMapper;
import com.dimension.square.mapper.UserFootprintMapper;
import com.dimension.square.mapper.UserIpTagMapper;
import com.dimension.square.mapper.UserMapper;
import com.dimension.square.service.ActivityService;
import com.dimension.square.service.UserService;
import com.dimension.square.util.JwtUtil;
import com.dimension.square.util.RedisUtil;
import com.dimension.square.vo.FavoriteVO;
import com.dimension.square.vo.FootprintVO;
import com.dimension.square.vo.SignupVO;
import com.dimension.square.vo.UserVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class UserServiceImpl implements UserService {

    private static final String TYPE_IP = "IP";
    private static final String TYPE_FLOOR = "FLOOR";
    private static final String TYPE_CATEGORY = "CATEGORY";
    private static final String TYPE_CUSTOM = "CUSTOM";

    /** 单用户足迹上限，超出删最早 */
    private static final int FOOTPRINT_LIMIT = 50;

    /** Redis key 前缀 */
    private static final String CACHE_USER_INFO = "user:info:";        // user:info:{userId} → UserVO（含兴趣档案）
    private static final String CACHE_INTEREST = "user:interest:";     // user:interest:{userId} → InterestProfile
    private static final long CACHE_TTL_MINUTES = 30;                  // 缓存有效期 30 分钟

    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private final UserIpTagMapper userIpTagMapper;
    private final UserFavoriteMapper userFavoriteMapper;
    private final UserFootprintMapper userFootprintMapper;
    private final UserActivitySignupMapper userActivitySignupMapper;
    private final ActivityService activityService;
    private final RedisUtil redisUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserServiceImpl(JwtUtil jwtUtil,
                           UserMapper userMapper,
                           UserIpTagMapper userIpTagMapper,
                           UserFavoriteMapper userFavoriteMapper,
                           UserFootprintMapper userFootprintMapper,
                           UserActivitySignupMapper userActivitySignupMapper,
                           ActivityService activityService,
                           RedisUtil redisUtil) {
        this.jwtUtil = jwtUtil;
        this.userMapper = userMapper;
        this.userIpTagMapper = userIpTagMapper;
        this.userFavoriteMapper = userFavoriteMapper;
        this.userFootprintMapper = userFootprintMapper;
        this.userActivitySignupMapper = userActivitySignupMapper;
        this.activityService = activityService;
        this.redisUtil = redisUtil;
    }

    @Override
    public UserVO register(UserRegisterReq req) {
        // 用户名查重
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername()));
        if (count > 0) {
            throw new BizException(ResultCode.USER_ALREADY_EXISTS);
        }

        // 写库
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setNickname(req.getNickname() != null && !req.getNickname().isBlank()
                ? req.getNickname() : req.getUsername());
        user.setPhone(req.getPhone());
        user.setGender(0);
        user.setStatus(1);
        userMapper.insert(user);

        return buildUserVO(user, true);
    }

    @Override
    public UserVO login(UserLoginReq req) {
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername()));
        if (user == null) {
            throw new BizException(ResultCode.USER_NOT_FOUND);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(ResultCode.FORBIDDEN, "账号已禁用");
        }
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new BizException(ResultCode.USER_PASSWORD_ERROR);
        }

        // 更新最后登录时间
        User update = new User();
        update.setId(user.getId());
        update.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(update);
        user.setLastLoginTime(update.getLastLoginTime());

        // 登录成功后预加载兴趣档案到缓存（异步非阻塞，失败不响登录）
        try {
            UserVO.InterestProfile profile = loadInterestFromCache(user.getId());
            if (profile != null) {
                redisUtil.set(CACHE_INTEREST + user.getId(), profile, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
            }
        } catch (Exception e) {
            // 缓存写入失败不影响登录
        }

        return buildUserVO(user, true);
    }

    @Override
    public UserVO info(Long userId) {
        // 优先读缓存（GenericFastJsonRedisSerializer 反序列化可能是 UserVO 或 LinkedHashMap，用 fastjson2 兜底转换）
        Object cached = redisUtil.get(CACHE_USER_INFO + userId);
        if (cached != null) {
            try {
                if (cached instanceof UserVO) {
                    return (UserVO) cached;
                }
                // fastjson2 兜底：将 LinkedHashMap 转为 UserVO
                UserVO cachedVO = com.alibaba.fastjson2.JSON.to(UserVO.class, cached);
                if (cachedVO != null && cachedVO.getId() != null) {
                    return cachedVO;
                }
            } catch (Exception e) {
                // 缓存转换失败，继续查 DB
            }
        }

        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.USER_NOT_FOUND);
        }
        UserVO vo = buildUserVO(user, false);
        vo.setInterest(loadInterestFromCache(userId));
        // 写缓存
        try {
            redisUtil.set(CACHE_USER_INFO + userId, vo, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
        } catch (Exception e) {
            // 缓存写入失败不影响主流程
        }
        return vo;
    }

    /**
     * 修复 B7：更新用户基本信息（昵称/头像/手机号）
     * 修复 I4：更新后清 user:info 缓存，避免 30min 内返回旧值
     */
    @Override
    public void updateInfo(Long userId, UserInfoUpdateReq req) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.USER_NOT_FOUND);
        }
        User upd = new User();
        upd.setId(userId);
        if (req.getNickname() != null && !req.getNickname().isBlank()) {
            upd.setNickname(req.getNickname().trim());
        }
        if (req.getAvatar() != null) {
            upd.setAvatar(req.getAvatar());
        }
        if (req.getPhone() != null) {
            upd.setPhone(req.getPhone());
        }
        if (req.getGender() != null) {
            upd.setGender(req.getGender());
        }
        if (req.getBio() != null) {
            upd.setBio(req.getBio());
        }
        if (req.getBirthday() != null) {
            upd.setBirthday(req.getBirthday());
        }
        userMapper.updateById(upd);
        // 清缓存
        redisUtil.delete(CACHE_USER_INFO + userId);
    }

    /**
     * 上传头像：保存图片到 images/avatar/，更新 user.avatar，清缓存，返回 URL
     * 文件名规则：{userId}_{timestamp}.{ext}，避免冲突
     * 注意：MultipartFile.transferTo() 对相对路径会解析到临时目录，必须用绝对路径
     */
    @Override
    public String uploadAvatar(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "请选择头像图片");
        }
        // 校验文件大小（2MB）
        if (file.getSize() > 2 * 1024 * 1024) {
            throw new BizException(ResultCode.PARAM_ERROR, "头像不能超过 2MB");
        }
        // 校验文件类型
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BizException(ResultCode.PARAM_ERROR, "仅支持图片格式");
        }
        // 取扩展名
        String originalName = file.getOriginalFilename();
        String ext = "png";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
        }
        // 保存到 images/avatar/ 目录（WebMvcConfig 已映射 /images/** → file:images/）
        // 关键：用绝对路径，避免 MultipartFile.transferTo() 把相对路径解析到临时目录
        java.io.File destDir = new java.io.File("images/avatar").getAbsoluteFile();
        if (!destDir.exists() && !destDir.mkdirs()) {
            log.error("创建头像目录失败: {}", destDir.getAbsolutePath());
            throw new BizException(ResultCode.SERVER_ERROR, "头像目录创建失败");
        }
        String fileName = userId + "_" + System.currentTimeMillis() + "." + ext;
        java.io.File destFile = new java.io.File(destDir, fileName);
        // 用 Path 方式写入，避免 transferTo(File) 对相对路径的二次解析问题
        try {
            java.nio.file.Files.copy(file.getInputStream(), destFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            log.info("头像保存成功: {}", destFile.getAbsolutePath());
        } catch (java.io.IOException e) {
            log.error("头像保存失败: destFile={}, error={}", destFile.getAbsolutePath(), e.getMessage(), e);
            throw new BizException(ResultCode.SERVER_ERROR, "头像保存失败：" + e.getMessage());
        }
        // 更新 user.avatar
        String avatarUrl = "/images/avatar/" + fileName;
        User upd = new User();
        upd.setId(userId);
        upd.setAvatar(avatarUrl);
        userMapper.updateById(upd);
        // 清缓存
        redisUtil.delete(CACHE_USER_INFO + userId);
        return avatarUrl;
    }

    @Override
    @Transactional
    public void setInterest(Long userId, InterestReq req) {
        // 先清空旧标签
        userIpTagMapper.delete(
                new LambdaQueryWrapper<UserIpTag>().eq(UserIpTag::getUserId, userId));

        // 再批量写入新标签
        List<UserIpTag> tags = new ArrayList<>();
        addTags(tags, userId, TYPE_IP, req.getIpTags());
        addTags(tags, userId, TYPE_FLOOR, req.getFloors());
        addTags(tags, userId, TYPE_CATEGORY, req.getCategoryTags());
        addTags(tags, userId, TYPE_CUSTOM, req.getCustomIps());

        if (!tags.isEmpty()) {
            tags.forEach(userIpTagMapper::insert);
        }

        // 失效缓存（用户信息 + 兴趣档案）
        redisUtil.delete(CACHE_USER_INFO + userId);
        redisUtil.delete(CACHE_INTEREST + userId);
    }

    /**
     * 加载用户兴趣档案：优先读 Redis，未命中读 DB 并回写缓存
     */
    private UserVO.InterestProfile loadInterestFromCache(Long userId) {
        Object cached = redisUtil.get(CACHE_INTEREST + userId);
        if (cached instanceof UserVO.InterestProfile) {
            return (UserVO.InterestProfile) cached;
        }
        UserVO.InterestProfile profile = loadInterest(userId);
        if (profile != null) {
            try {
                redisUtil.set(CACHE_INTEREST + userId, profile, CACHE_TTL_MINUTES, TimeUnit.MINUTES);
            } catch (Exception e) {
                // 缓存写入失败忽略
            }
        }
        return profile;
    }

    /**
     * 加载用户兴趣档案，按 tag_type 分组
     */
    private UserVO.InterestProfile loadInterest(Long userId) {
        List<UserIpTag> tags = userIpTagMapper.selectList(
                new LambdaQueryWrapper<UserIpTag>().eq(UserIpTag::getUserId, userId));
        if (tags.isEmpty()) {
            return null;
        }
        UserVO.InterestProfile profile = new UserVO.InterestProfile();
        profile.setIpTags(new ArrayList<>());
        profile.setFloors(new ArrayList<>());
        profile.setCategoryTags(new ArrayList<>());
        profile.setCustomIps(new ArrayList<>());
        for (UserIpTag tag : tags) {
            switch (tag.getTagType()) {
                case TYPE_IP -> profile.getIpTags().add(tag.getTagName());
                case TYPE_FLOOR -> profile.getFloors().add(tag.getTagName());
                case TYPE_CATEGORY -> profile.getCategoryTags().add(tag.getTagName());
                case TYPE_CUSTOM -> profile.getCustomIps().add(tag.getTagName());
            }
        }
        return profile;
    }

    /**
     * 批量构建标签实体
     */
    private void addTags(List<UserIpTag> tags, Long userId, String type, List<String> names) {
        if (names == null || names.isEmpty()) {
            return;
        }
        names.stream().filter(n -> n != null && !n.isBlank()).distinct().forEach(name -> {
            UserIpTag tag = new UserIpTag();
            tag.setUserId(userId);
            tag.setTagName(name.trim());
            tag.setTagType(type);
            tag.setTagWeight(0);
            tags.add(tag);
        });
    }

    @Override
    public List<FavoriteVO> favorites(Long userId) {
        List<UserFavorite> list = userFavoriteMapper.selectList(
                new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .orderByDesc(UserFavorite::getCreateTime));
        return list.stream().map(this::toFavoriteVO).collect(Collectors.toList());
    }

    @Override
    public void addFavorite(Long userId, FavoriteReq req) {
        UserFavorite exist = userFavoriteMapper.selectOne(
                new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .eq(UserFavorite::getTargetType, req.getTargetType())
                        .eq(UserFavorite::getTargetId, req.getTargetId()));
        if (exist != null) {
            // 已收藏：仅刷新快照，保留原始收藏时间
            UserFavorite upd = new UserFavorite();
            upd.setId(exist.getId());
            upd.setTargetTitle(req.getTargetTitle());
            upd.setTargetCover(req.getTargetCover());
            userFavoriteMapper.updateById(upd);
            return;
        }
        UserFavorite fav = new UserFavorite();
        fav.setUserId(userId);
        fav.setTargetType(req.getTargetType());
        fav.setTargetId(req.getTargetId());
        fav.setTargetTitle(req.getTargetTitle());
        fav.setTargetCover(req.getTargetCover());
        userFavoriteMapper.insert(fav);
    }

    @Override
    public void removeFavorite(Long userId, String targetType, Long targetId) {
        userFavoriteMapper.delete(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .eq(UserFavorite::getTargetType, targetType)
                .eq(UserFavorite::getTargetId, targetId));
    }

    @Override
    public List<FootprintVO> footprints(Long userId) {
        List<UserFootprint> list = userFootprintMapper.selectList(
                new LambdaQueryWrapper<UserFootprint>()
                        .eq(UserFootprint::getUserId, userId)
                        .orderByDesc(UserFootprint::getCreateTime));
        return list.stream().map(this::toFootprintVO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void addFootprint(Long userId, FootprintReq req) {
        // 删旧（含时间）：保证同一目标仅一条记录，新插入拿到最新时间
        userFootprintMapper.delete(new LambdaQueryWrapper<UserFootprint>()
                .eq(UserFootprint::getUserId, userId)
                .eq(UserFootprint::getTargetType, req.getTargetType())
                .eq(UserFootprint::getTargetId, req.getTargetId()));

        UserFootprint fp = new UserFootprint();
        fp.setUserId(userId);
        fp.setTargetType(req.getTargetType());
        fp.setTargetId(req.getTargetId());
        fp.setTargetTitle(req.getTargetTitle());
        fp.setTargetCover(req.getTargetCover());
        userFootprintMapper.insert(fp);

        // 超上限删最早
        Long count = userFootprintMapper.selectCount(
                new LambdaQueryWrapper<UserFootprint>().eq(UserFootprint::getUserId, userId));
        if (count > FOOTPRINT_LIMIT) {
            List<UserFootprint> old = userFootprintMapper.selectList(
                    new LambdaQueryWrapper<UserFootprint>()
                            .eq(UserFootprint::getUserId, userId)
                            .orderByAsc(UserFootprint::getCreateTime)
                            .last("LIMIT " + (count - FOOTPRINT_LIMIT)));
            old.forEach(f -> userFootprintMapper.deleteById(f.getId()));
        }
    }

    private FavoriteVO toFavoriteVO(UserFavorite f) {
        FavoriteVO vo = new FavoriteVO();
        vo.setId(f.getId());
        vo.setTargetType(f.getTargetType());
        vo.setTargetId(f.getTargetId());
        vo.setTitle(f.getTargetTitle());
        vo.setCover(f.getTargetCover());
        vo.setCreatedAt(f.getCreateTime());
        return vo;
    }

    private FootprintVO toFootprintVO(UserFootprint f) {
        FootprintVO vo = new FootprintVO();
        vo.setId(f.getId());
        vo.setTargetType(f.getTargetType());
        vo.setTargetId(f.getTargetId());
        vo.setTitle(f.getTargetTitle());
        vo.setCover(f.getTargetCover());
        vo.setViewedAt(f.getCreateTime());
        return vo;
    }

    @Override
    public void clearFootprints(Long userId) {
        userFootprintMapper.delete(new LambdaQueryWrapper<UserFootprint>()
                .eq(UserFootprint::getUserId, userId));
    }

    @Override
    public List<SignupVO> mySignups(Long userId) {
        List<UserActivitySignup> list = userActivitySignupMapper.selectList(
                new LambdaQueryWrapper<UserActivitySignup>()
                        .eq(UserActivitySignup::getUserId, userId)
                        .orderByDesc(UserActivitySignup::getCreateTime));
        return list.stream().map(this::toSignupVO).collect(Collectors.toList());
    }

    @Override
    public void cancelSignup(Long userId, Long activityId) {
        // 修复 I1：委托 ActivityService 统一处理 delete + signup_count-1 + 清缓存
        // 此入口为全量取消（dates=null）
        activityService.cancelSignup(activityId, userId, null);
    }

    private SignupVO toSignupVO(UserActivitySignup s) {
        SignupVO vo = new SignupVO();
        vo.setId(s.getId());
        vo.setActivityId(s.getActivityId());
        vo.setDates(parseDates(s.getSignupDates()));
        vo.setCreatedAt(s.getCreateTime());
        return vo;
    }

    private List<String> parseDates(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            List<String> list = objectMapper.readValue(json, new TypeReference<List<String>>() {});
            return list == null ? Collections.emptyList() : list;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    /**
     * User 实体转 UserVO，flag 控制是否生成 token
     */
    private UserVO buildUserVO(User user, boolean withToken) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setGender(user.getGender());
        vo.setBio(user.getBio());
        vo.setBirthday(user.getBirthday());
        vo.setLastLoginTime(user.getLastLoginTime());
        vo.setCreateTime(user.getCreateTime());
        if (withToken) {
            vo.setToken(jwtUtil.generateToken(user.getId(), user.getUsername()));
        }
        return vo;
    }
}

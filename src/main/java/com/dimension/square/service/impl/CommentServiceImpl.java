package com.dimension.square.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dimension.square.comment.EmojiMetaLoader;
import com.dimension.square.common.BizException;
import com.dimension.square.common.PageResult;
import com.dimension.square.common.ResultCode;
import com.dimension.square.dto.CommentCreateReq;
import com.dimension.square.entity.Activity;
import com.dimension.square.entity.Comment;
import com.dimension.square.entity.Product;
import com.dimension.square.entity.Store;
import com.dimension.square.entity.User;
import com.dimension.square.mapper.ActivityMapper;
import com.dimension.square.mapper.CommentMapper;
import com.dimension.square.mapper.ProductMapper;
import com.dimension.square.mapper.StoreMapper;
import com.dimension.square.mapper.UserMapper;
import com.dimension.square.service.CommentLikeService;
import com.dimension.square.service.CommentService;
import com.dimension.square.service.NotificationService;
import com.dimension.square.util.RedisUtil;
import com.dimension.square.vo.CommentVO;
import com.dimension.square.vo.TagStatVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 评论服务实现
 * - 两层嵌套：根评论 + 一层回复（视觉层用 @某人 伪多级）
 * - 梗评 tag 必填
 * - 表情包短码校验（防 XSS：只允许 EmojiMetaLoader 登记的短码）
 * - 上下架校验：活动未下架/商品上架/商家未停业 才可评论
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentMapper commentMapper;
    private final UserMapper userMapper;
    private final ProductMapper productMapper;
    private final StoreMapper storeMapper;
    private final ActivityMapper activityMapper;
    private final EmojiMetaLoader emojiMetaLoader;
    private final NotificationService notificationService;
    private final CommentLikeService commentLikeService;
    private final RedisUtil redisUtil;

    /** 表情短码正则：[xxx] */
    private static final Pattern EMOJI_PATTERN = Pattern.compile("\\[([a-zA-Z]+)]");

    /** 梗评分布统计 Redis 缓存 key 前缀（评论增删时失效） */
    private static final String TAG_STATS_KEY = "comment:tagstats:";
    private static final long TAG_STATS_TTL_MINUTES = 10L;

    @Override
    public PageResult<CommentVO> list(String targetType, Long targetId, String sort, Integer page, Integer size) {
        Long currentUserId = com.dimension.square.util.UserContext.getUserId();

        // 1. 查根评论（parent_id=0）
        LambdaQueryWrapper<Comment> rootWrapper = new LambdaQueryWrapper<Comment>()
                .eq(Comment::getTargetType, targetType)
                .eq(Comment::getTargetId, targetId)
                .eq(Comment::getParentId, 0L)
                .orderByDesc("hot".equalsIgnoreCase(sort)
                        ? Comment::getLikeCount
                        : Comment::getCreateTime);
        Page<Comment> rootPage = commentMapper.selectPage(
                new Page<>(page, size), rootWrapper);

        if (rootPage.getRecords().isEmpty()) {
            return PageResult.empty();
        }

        // 2. 批量查这一页根评论的所有一层回复（按 root_id 聚合，时间正序）
        List<Long> rootIds = rootPage.getRecords().stream().map(Comment::getId).toList();
        LambdaQueryWrapper<Comment> replyWrapper = new LambdaQueryWrapper<Comment>()
                .in(Comment::getRootId, rootIds)
                .orderByAsc(Comment::getCreateTime);
        List<Comment> replies = commentMapper.selectList(replyWrapper);

        // 3. 批量查用户信息（根评论作者 + 回复作者 + 被@回复人）
        Map<Long, User> userMap = batchLoadUsers(rootPage.getRecords(), replies);

        // 4. 批量判断当前用户对每条评论的点赞状态
        java.util.Set<Long> likedCommentIds = (currentUserId == null)
                ? java.util.Collections.emptySet()
                : batchQueryLiked(currentUserId, rootPage.getRecords(), replies);

        // 5. 组装 VO
        Map<Long, List<CommentVO>> replyMap = new HashMap<>();
        for (Comment r : replies) {
            CommentVO vo = toVO(r, userMap, likedCommentIds.contains(r.getId()));
            replyMap.computeIfAbsent(r.getRootId(), k -> new ArrayList<>()).add(vo);
        }
        List<CommentVO> rootVOs = rootPage.getRecords().stream()
                .map(c -> {
                    CommentVO vo = toVO(c, userMap, likedCommentIds.contains(c.getId()));
                    vo.setReplies(replyMap.getOrDefault(c.getId(), new ArrayList<>()));
                    return vo;
                })
                .toList();

        return PageResult.of(rootVOs, rootPage.getTotal(), rootPage.getCurrent(), rootPage.getSize());
    }

    @Override
    @Transactional
    public CommentVO create(Long userId, CommentCreateReq req) {
        // 1. 校验表情短码合法性（防 XSS）
        validateEmojis(req.getContent());

        // 2. 校验目标对象可评论（上下架）
        validateTargetCommentable(req.getTargetType(), req.getTargetId());

        // 3. 构建评论实体
        Comment comment = new Comment();
        comment.setUserId(userId);
        comment.setTargetType(req.getTargetType());
        comment.setTargetId(req.getTargetId());
        comment.setContent(req.getContent());
        comment.setTag(req.getTag());
        comment.setLikeCount(0);
        comment.setReplyCount(0);

        if (req.getParentId() == null || req.getParentId() == 0L) {
            // 根评论
            comment.setParentId(0L);
            comment.setRootId(0L);
            comment.setReplyToUserId(null);
        } else {
            // 回复：校验父评论存在且同目标
            Comment parent = commentMapper.selectById(req.getParentId());
            if (parent == null || parent.getDeleted() == 1) {
                throw new BizException(ResultCode.NOT_FOUND, "父评论不存在");
            }
            if (!parent.getTargetType().equals(req.getTargetType())
                    || !parent.getTargetId().equals(req.getTargetId())) {
                throw new BizException(ResultCode.PARAM_ERROR, "回复目标与父评论不一致");
            }
            // root_id 指向根评论：父评论是根则用父 id，否则用父的 root_id
            Long rootId = parent.getParentId() == 0L ? parent.getId() : parent.getRootId();
            comment.setParentId(req.getParentId());
            comment.setRootId(rootId);
            comment.setReplyToUserId(req.getReplyToUserId());

            // 根评论回复数 +1（冗余字段，避免每次 count）
            incrementReplyCount(rootId);
        }

        commentMapper.insert(comment);

        // 4. 发送通知（回复通知根评论作者 + 被@的人；不通知自己）
        if (comment.getRootId() != 0L && comment.getReplyToUserId() != null
                && !comment.getReplyToUserId().equals(userId)) {
            notificationService.notifyReply(userId, comment.getReplyToUserId(), comment);
        }

        // 4.5 评论新增后，该目标的梗评分布已变化，失效缓存
        invalidateTagStats(req.getTargetType(), req.getTargetId());

        // 5. 返回 VO
        User author = userMapper.selectById(userId);
        Map<Long, User> userMap = new HashMap<>();
        userMap.put(userId, author);
        if (comment.getReplyToUserId() != null && !userMap.containsKey(comment.getReplyToUserId())) {
            userMap.put(comment.getReplyToUserId(), userMapper.selectById(comment.getReplyToUserId()));
        }
        return toVO(comment, userMap, null);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || comment.getDeleted() == 1) {
            throw new BizException(ResultCode.NOT_FOUND, "评论不存在");
        }
        if (!comment.getUserId().equals(userId)) {
            throw new BizException(ResultCode.FORBIDDEN, "只能删除自己的评论");
        }
        // 有回复的评论：逻辑删除，保留占位（前端显示"该评论已删除"）
        // 无回复的评论：逻辑删除即可（MyBatis-Plus @TableLogic 自动处理）
        commentMapper.deleteById(commentId);

        // 评论删除后，该目标的梗评分布已变化，失效缓存
        invalidateTagStats(comment.getTargetType(), comment.getTargetId());
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<TagStatVO> tagStats(String targetType, Long targetId) {
        // 1. 先查 Redis 缓存
        String cacheKey = TAG_STATS_KEY + targetType + ":" + targetId;
        try {
            Object cached = redisUtil.get(cacheKey);
            if (cached instanceof List) {
                return (List<TagStatVO>) cached;
            }
        } catch (Exception e) {
            log.warn("读取梗评统计缓存失败，回源 DB", e);
        }

        // 2. 回源：查所有未删除评论的 tag 分组计数
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<Comment>()
                .eq(Comment::getTargetType, targetType)
                .eq(Comment::getTargetId, targetId)
                .select(Comment::getTag);
        List<Comment> all = commentMapper.selectList(wrapper);

        Map<String, Long> counts = new HashMap<>();
        // 保证 6 个标签都出现（即使 0 条也显示）
        for (String tag : Arrays.asList("夯", "顶级", "乐", "寄", "NPC", "拉完了")) {
            counts.put(tag, 0L);
        }
        for (Comment c : all) {
            if (c.getTag() != null) {
                counts.merge(c.getTag(), 1L, Long::sum);
            }
        }
        List<TagStatVO> result = counts.entrySet().stream()
                .map(e -> {
                    TagStatVO vo = new TagStatVO();
                    vo.setTag(e.getKey());
                    vo.setCount(e.getValue());
                    return vo;
                })
                .toList();

        // 3. 回填缓存（10 分钟 TTL，评论增删时主动失效）
        try {
            redisUtil.set(cacheKey, result, TAG_STATS_TTL_MINUTES, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("写入梗评统计缓存失败", e);
        }
        return result;
    }

    // ---------- 私有工具 ----------

    /** 失效某目标的梗评分布缓存（评论增删时调用） */
    private void invalidateTagStats(String targetType, Long targetId) {
        try {
            redisUtil.delete(TAG_STATS_KEY + targetType + ":" + targetId);
        } catch (Exception e) {
            log.warn("失效梗评统计缓存失败", e);
        }
    }

    /** 批量加载用户信息（作者 + 被@回复人） */
    private Map<Long, User> batchLoadUsers(List<Comment> roots, List<Comment> replies) {
        Map<Long, User> map = new HashMap<>();
        List<Long> ids = new ArrayList<>();
        for (Comment c : roots) {
            if (c.getUserId() != null) ids.add(c.getUserId());
            if (c.getReplyToUserId() != null) ids.add(c.getReplyToUserId());
        }
        for (Comment c : replies) {
            if (c.getUserId() != null) ids.add(c.getUserId());
            if (c.getReplyToUserId() != null) ids.add(c.getReplyToUserId());
        }
        if (ids.isEmpty()) return map;
        List<User> users = userMapper.selectBatchIds(ids);
        for (User u : users) {
            map.put(u.getId(), u);
        }
        return map;
    }

    /** Comment → VO（liked 由点赞服务补，这里传 null） */
    private CommentVO toVO(Comment c, Map<Long, User> userMap, Boolean liked) {
        CommentVO vo = new CommentVO();
        vo.setId(c.getId());
        vo.setUserId(c.getUserId());
        User author = userMap.get(c.getUserId());
        vo.setUsername(author != null ? author.getNickname() : "未知用户");
        vo.setAvatar(author != null ? author.getAvatar() : null);
        vo.setTargetType(c.getTargetType());
        vo.setTargetId(c.getTargetId());
        vo.setParentId(c.getParentId());
        vo.setRootId(c.getRootId());
        vo.setReplyToUserId(c.getReplyToUserId());
        if (c.getReplyToUserId() != null) {
            User replyTo = userMap.get(c.getReplyToUserId());
            vo.setReplyToUsername(replyTo != null ? replyTo.getNickname() : null);
        }
        vo.setContent(c.getContent());
        vo.setTag(c.getTag());
        vo.setLikeCount(c.getLikeCount());
        vo.setReplyCount(c.getReplyCount());
        vo.setLiked(liked);
        vo.setCreateTime(c.getCreateTime());
        return vo;
    }

    /** 校验表情短码：只允许 EmojiMetaLoader 登记的短码，防 XSS */
    private void validateEmojis(String content) {
        Matcher m = EMOJI_PATTERN.matcher(content);
        while (m.find()) {
            String key = m.group(1);
            if (!emojiMetaLoader.isValidKey(key)) {
                throw new BizException(ResultCode.PARAM_ERROR, "无效的表情短码: [" + key + "]");
            }
        }
    }

    /** 校验目标对象可评论 */
    private void validateTargetCommentable(String targetType, Long targetId) {
        switch (targetType) {
            case "PRODUCT" -> {
                Product p = productMapper.selectById(targetId);
                if (p == null || p.getDeleted() == 1) {
                    throw new BizException(ResultCode.NOT_FOUND, "商品不存在");
                }
                if (p.getStatus() != null && p.getStatus() == 0) {
                    throw new BizException(ResultCode.RESOURCE_OFFLINE, "商品已下架，不可评论");
                }
            }
            case "STORE" -> {
                Store s = storeMapper.selectById(targetId);
                if (s == null || s.getDeleted() == 1) {
                    throw new BizException(ResultCode.NOT_FOUND, "商家不存在");
                }
                if (s.getStatus() != null && s.getStatus() == 0) {
                    throw new BizException(ResultCode.RESOURCE_OFFLINE, "商家已停业，不可评论");
                }
            }
            case "ACTIVITY" -> {
                Activity a = activityMapper.selectById(targetId);
                if (a == null || a.getDeleted() == 1) {
                    throw new BizException(ResultCode.NOT_FOUND, "活动不存在");
                }
                if (a.getStatus() != null && a.getStatus() == 0) {
                    throw new BizException(ResultCode.RESOURCE_OFFLINE, "活动已下架，不可评论");
                }
            }
            default -> throw new BizException(ResultCode.PARAM_ERROR, "未知评论目标类型: " + targetType);
        }
    }

    /** 根评论回复数 +1（冗余字段，避免每次 count） */
    private void incrementReplyCount(Long rootId) {
        Comment root = commentMapper.selectById(rootId);
        if (root != null) {
            root.setReplyCount((root.getReplyCount() == null ? 0 : root.getReplyCount()) + 1);
            commentMapper.updateById(root);
        }
    }

    /** 批量查询当前用户点赞过的评论ID集合（Redis 批量判断） */
    private java.util.Set<Long> batchQueryLiked(Long userId, List<Comment> roots, List<Comment> replies) {
        java.util.Set<Long> result = new java.util.HashSet<>();
        // 逐条查 Redis Set isMember（评论数量有限，可接受）
        for (Comment c : roots) {
            if (commentLikeService.isLiked(userId, c.getId())) result.add(c.getId());
        }
        for (Comment c : replies) {
            if (commentLikeService.isLiked(userId, c.getId())) result.add(c.getId());
        }
        return result;
    }
}

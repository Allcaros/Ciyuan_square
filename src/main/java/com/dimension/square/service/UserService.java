package com.dimension.square.service;

import com.dimension.square.dto.FavoriteReq;
import com.dimension.square.dto.FootprintReq;
import com.dimension.square.dto.InterestReq;
import com.dimension.square.dto.UserInfoUpdateReq;
import com.dimension.square.dto.UserLoginReq;
import com.dimension.square.dto.UserRegisterReq;
import com.dimension.square.vo.FavoriteVO;
import com.dimension.square.vo.FootprintVO;
import com.dimension.square.vo.SignupVO;
import com.dimension.square.vo.UserVO;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface UserService {

    UserVO register(UserRegisterReq req);

    UserVO login(UserLoginReq req);

    UserVO info(Long userId);

    /** 修复 B7：更新用户基本信息（昵称/头像/手机号），清 user:info 缓存 */
    void updateInfo(Long userId, UserInfoUpdateReq req);

    /** 上传头像：保存图片到 images/avatar/，更新 user.avatar，清缓存，返回 URL */
    String uploadAvatar(Long userId, MultipartFile file);

    void setInterest(Long userId, InterestReq req);

    /** 收藏列表（按收藏时间倒序） */
    List<FavoriteVO> favorites(Long userId);

    /** 收藏写入：已存在则刷新快照，不存在则插入（幂等） */
    void addFavorite(Long userId, FavoriteReq req);

    /** 取消收藏 */
    void removeFavorite(Long userId, String targetType, Long targetId);

    /** 足迹列表（按访问时间倒序） */
    List<FootprintVO> footprints(Long userId);

    /** 足迹写入：已存在则更新访问时间，不存在则插入；超过上限删最早的 */
    void addFootprint(Long userId, FootprintReq req);

    /** 清空足迹 */
    void clearFootprints(Long userId);

    /** 我的报名活动列表（按报名时间倒序） */
    List<SignupVO> mySignups(Long userId);

    /** 取消活动报名 */
    void cancelSignup(Long userId, Long activityId);
}

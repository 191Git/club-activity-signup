package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityComment;
import com.example.clubactivitysignup.entity.ActivityWish;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.repository.ActivityCommentRepository;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.repository.ActivityWishRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 活动互动业务层：期待（想看）、讨论区留言、浏览计数。
 */
@Service
@Transactional(readOnly = true)
public class InteractionService {

    private final ActivityRepository activityRepository;
    private final ActivityWishRepository wishRepository;
    private final ActivityCommentRepository commentRepository;

    public InteractionService(ActivityRepository activityRepository,
                              ActivityWishRepository wishRepository,
                              ActivityCommentRepository commentRepository) {
        this.activityRepository = activityRepository;
        this.wishRepository = wishRepository;
        this.commentRepository = commentRepository;
    }

    /** 切换“期待”状态，返回切换后是否已期待。 */
    @Transactional
    public boolean toggleWish(Long activityId, User user) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new BusinessException("活动不存在或已被删除"));
        var existing = wishRepository.findByActivityIdAndUserId(activityId, user.getId());
        if (existing.isPresent()) {
            wishRepository.delete(existing.get());
            return false;
        }
        wishRepository.save(new ActivityWish(activity, user));
        return true;
    }

    public long wishCount(Long activityId) {
        return wishRepository.countByActivityId(activityId);
    }

    public boolean hasWished(Long activityId, Long userId) {
        return userId != null && wishRepository.existsByActivityIdAndUserId(activityId, userId);
    }

    /** 新增留言：管理员、学校审批员或活动负责人记为“官方回复”。 */
    @Transactional
    public ActivityComment addComment(Long activityId, User user, String content) {
        if (!StringUtils.hasText(content)) {
            throw new BusinessException("留言内容不能为空");
        }
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new BusinessException("活动不存在或已被删除"));
        String text = content.trim();
        if (text.length() > 500) {
            text = text.substring(0, 500);
        }
        boolean staff = user.isAdmin()
                || user.getRole() == com.example.clubactivitysignup.entity.UserRole.SCHOOL
                || (activity.getApplicant() != null && activity.getApplicant().getId().equals(user.getId()));
        return commentRepository.save(new ActivityComment(activity, user, text, staff));
    }

    public List<ActivityComment> comments(Long activityId) {
        return commentRepository.findByActivityIdOrderByCreatedAtAsc(activityId);
    }

    public long commentCount(Long activityId) {
        return commentRepository.countByActivityId(activityId);
    }
}

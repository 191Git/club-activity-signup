package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.dto.social.CelebrationDto;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityCelebration;
import com.example.clubactivitysignup.entity.CelebrationType;
import com.example.clubactivitysignup.repository.ActivityCelebrationRepository;
import com.example.clubactivitysignup.repository.ActivityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 期待/撒花点击：每次插一条记录，只驱动前端特效，不影响原有热度计算。
 */
@Service
public class CelebrationService {

    private final ActivityCelebrationRepository celebrationRepository;
    private final ActivityRepository activityRepository;

    public CelebrationService(ActivityCelebrationRepository celebrationRepository,
                              ActivityRepository activityRepository) {
        this.celebrationRepository = celebrationRepository;
        this.activityRepository = activityRepository;
    }

    @Transactional
    public CelebrationDto click(Long activityId, Long userId, CelebrationType type) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new BizException(404, "活动不存在或已被删除"));
        if (type == CelebrationType.CELEBRATE && activity.getStatus() != com.example.clubactivitysignup.entity.ActivityStatus.FINISHED) {
            throw new BizException(400, "活动尚未结束，暂不能撒花");
        }
        celebrationRepository.save(new ActivityCelebration(activity, userId, type));
        return counts(activityId);
    }

    public CelebrationDto counts(Long activityId) {
        long wish = celebrationRepository.countByActivityIdAndType(activityId, CelebrationType.WISH);
        long celebrate = celebrationRepository.countByActivityIdAndType(activityId, CelebrationType.CELEBRATE);
        return new CelebrationDto(wish, celebrate, wish + celebrate);
    }
}

package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.ActivityCelebration;
import com.example.clubactivitysignup.entity.CelebrationType;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 期待/撒花点击数据访问层。
 */
public interface ActivityCelebrationRepository extends JpaRepository<ActivityCelebration, Long> {

    long countByActivityIdAndType(Long activityId, CelebrationType type);

    long countByActivityId(Long activityId);
}

package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.ActivityCelebration;
import com.example.clubactivitysignup.entity.CelebrationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * 期待/撒花点击数据访问层。
 */
public interface ActivityCelebrationRepository extends JpaRepository<ActivityCelebration, Long> {

    long countByActivityIdAndType(Long activityId, CelebrationType type);

    long countByActivityId(Long activityId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from ActivityCelebration c where c.activity.id = :activityId")
    void deleteByActivityId(@Param("activityId") Long activityId);
}

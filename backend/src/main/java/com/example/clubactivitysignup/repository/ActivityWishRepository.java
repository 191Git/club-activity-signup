package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.ActivityWish;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * 活动期待（想看）数据访问层。
 */
public interface ActivityWishRepository extends JpaRepository<ActivityWish, Long> {

    long countByActivityId(Long activityId);

    boolean existsByActivityIdAndUserId(Long activityId, Long userId);

    Optional<ActivityWish> findByActivityIdAndUserId(Long activityId, Long userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from ActivityWish w where w.activity.id = :activityId")
    void deleteByActivityId(@Param("activityId") Long activityId);
}

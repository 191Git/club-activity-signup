package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.ActivityWish;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 活动期待（想看）数据访问层。
 */
public interface ActivityWishRepository extends JpaRepository<ActivityWish, Long> {

    long countByActivityId(Long activityId);

    boolean existsByActivityIdAndUserId(Long activityId, Long userId);

    Optional<ActivityWish> findByActivityIdAndUserId(Long activityId, Long userId);
}

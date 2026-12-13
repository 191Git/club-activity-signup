package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.ActivityEvaluation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 活动评价数据访问层。
 */
public interface ActivityEvaluationRepository extends JpaRepository<ActivityEvaluation, Long> {

    Page<ActivityEvaluation> findByActivityIdAndDeletedFalseOrderByCreatedAtDesc(Long activityId, Pageable pageable);

    boolean existsByActivityIdAndUserId(Long activityId, Long userId);
}

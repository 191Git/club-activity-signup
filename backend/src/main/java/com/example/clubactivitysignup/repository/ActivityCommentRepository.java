package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.ActivityComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 活动讨论区留言数据访问层。
 */
public interface ActivityCommentRepository extends JpaRepository<ActivityComment, Long> {

    List<ActivityComment> findByActivityIdOrderByCreatedAtAsc(Long activityId);

    long countByActivityId(Long activityId);
}

package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.ActivityComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 活动讨论区留言数据访问层。
 */
public interface ActivityCommentRepository extends JpaRepository<ActivityComment, Long> {

    List<ActivityComment> findByActivityIdOrderByCreatedAtAsc(Long activityId);

    long countByActivityId(Long activityId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from ActivityComment c where c.activity.id = :activityId")
    void deleteByActivityId(@Param("activityId") Long activityId);
}

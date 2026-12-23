package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.ActivityAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 活动附件数据访问层。
 */
public interface ActivityAttachmentRepository extends JpaRepository<ActivityAttachment, Long> {

    List<ActivityAttachment> findByActivityIdOrderByUploadedAtDesc(Long activityId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from ActivityAttachment a where a.activityId = :activityId")
    void deleteByActivityId(@Param("activityId") Long activityId);
}

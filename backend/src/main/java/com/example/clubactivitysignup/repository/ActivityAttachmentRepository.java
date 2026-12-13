package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.ActivityAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 活动附件数据访问层。
 */
public interface ActivityAttachmentRepository extends JpaRepository<ActivityAttachment, Long> {

    List<ActivityAttachment> findByActivityIdOrderByUploadedAtDesc(Long activityId);
}

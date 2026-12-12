package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 审计日志数据访问层。
 */
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByActionAndTargetIdOrderByCreatedAtDesc(String action, Long targetId);

    long countByAction(String action);
}

package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.entity.AuditLog;
import com.example.clubactivitysignup.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 审计日志写入：只记录动作、目标与简述，绝不写入 token / 密码 / 请求体。
 * <p>审计失败不影响主业务，只记录错误日志。</p>
 */
@Service
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(Long actorId, String actorName, String action, String targetType,
                       Long targetId, String detail) {
        try {
            String safeDetail = StringUtils.hasText(detail) && detail.length() > 500
                    ? detail.substring(0, 500) : detail;
            auditLogRepository.save(new AuditLog(actorId, actorName, action, targetType, targetId, safeDetail, true));
            log.info("审计记录 action={} targetType={} targetId={} actorId={}", action, targetType, targetId, actorId);
        } catch (RuntimeException ex) {
            log.error("审计写入失败 action={} targetId={}", action, targetId, ex);
        }
    }
}

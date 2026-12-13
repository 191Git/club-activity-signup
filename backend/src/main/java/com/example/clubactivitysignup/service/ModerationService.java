package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.common.AnonymousNames;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.config.SensitiveWordFilter;
import com.example.clubactivitysignup.dto.activity.PageDto;
import com.example.clubactivitysignup.dto.social.BlockedUserDto;
import com.example.clubactivitysignup.dto.social.ReportHandleRequest;
import com.example.clubactivitysignup.dto.social.ReportItemDto;
import com.example.clubactivitysignup.entity.ActivityComment;
import com.example.clubactivitysignup.entity.PrivateMessage;
import com.example.clubactivitysignup.entity.Report;
import com.example.clubactivitysignup.entity.ReportStatus;
import com.example.clubactivitysignup.entity.ReportTargetType;
import com.example.clubactivitysignup.entity.UserBlock;
import com.example.clubactivitysignup.repository.ActivityCommentRepository;
import com.example.clubactivitysignup.repository.PrivateMessageRepository;
import com.example.clubactivitysignup.repository.ReportRepository;
import com.example.clubactivitysignup.repository.UserBlockRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 举报 / 拉黑 / 处理端业务。
 */
@Service
public class ModerationService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final ReportRepository reportRepository;
    private final UserBlockRepository userBlockRepository;
    private final ActivityCommentRepository commentRepository;
    private final PrivateMessageRepository messageRepository;
    private final SensitiveWordFilter sensitiveWordFilter;
    private final AuditLogService auditLogService;

    public ModerationService(ReportRepository reportRepository, UserBlockRepository userBlockRepository,
                             ActivityCommentRepository commentRepository, PrivateMessageRepository messageRepository,
                             SensitiveWordFilter sensitiveWordFilter, AuditLogService auditLogService) {
        this.reportRepository = reportRepository;
        this.userBlockRepository = userBlockRepository;
        this.commentRepository = commentRepository;
        this.messageRepository = messageRepository;
        this.sensitiveWordFilter = sensitiveWordFilter;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public void block(Long blockerId, Long blockedId) {
        if (blockedId == null) {
            throw new BizException(400, "请选择要拉黑的用户");
        }
        if (blockerId.equals(blockedId)) {
            throw new BizException(400, "不能拉黑自己");
        }
        if (userBlockRepository.existsByBlockerIdAndBlockedId(blockerId, blockedId)) {
            throw new BizException(400, "你已经拉黑过该用户");
        }
        userBlockRepository.save(new UserBlock(blockerId, blockedId));
    }

    @Transactional
    public void unblock(Long blockerId, Long blockedId) {
        userBlockRepository.deleteByBlockerIdAndBlockedId(blockerId, blockedId);
    }

    public List<BlockedUserDto> blockedList(Long blockerId) {
        return userBlockRepository.findByBlockerIdOrderByCreatedAtDesc(blockerId).stream()
                .map(block -> new BlockedUserDto(block.getBlockedId(), AnonymousNames.of(block.getBlockedId())))
                .toList();
    }

    /** 举报评论（原因先过滤敏感词）。 */
    @Transactional
    public void reportComment(Long commentId, Long reporterId, String reason) {
        ActivityComment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new BizException(404, "评论不存在或已被删除"));
        sensitiveWordFilter.assertClean(reason);
        Report report = new Report();
        report.setReporterId(reporterId);
        report.setTargetType(ReportTargetType.COMMENT);
        report.setTargetId(comment.getId());
        report.setReason(reason.trim());
        reportRepository.save(report);
    }

    public PageDto<ReportItemDto> reports(ReportStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Report> result = status == null
                ? reportRepository.findAllByOrderByCreatedAtDesc(pageable)
                : reportRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
        return PageDto.of(result, this::toItem);
    }

    private ReportItemDto toItem(Report report) {
        String summary = "";
        if (report.getTargetType() == ReportTargetType.COMMENT) {
            summary = commentRepository.findById(report.getTargetId())
                    .map(ActivityComment::getContent).orElse("内容已删除");
        } else {
            summary = messageRepository.findById(report.getTargetId())
                    .map(PrivateMessage::getContent).orElse("内容已删除");
        }
        if (summary.length() > 40) {
            summary = summary.substring(0, 40) + "…";
        }
        return new ReportItemDto(
                report.getId(),
                report.getTargetType().name(),
                report.getTargetId(),
                report.getReason(),
                report.getStatus().name(),
                AnonymousNames.of(report.getReporterId()),
                summary,
                report.getCreatedAt() == null ? "" : report.getCreatedAt().format(TIME));
    }

    @Transactional
    public void handle(Long reportId, ReportHandleRequest request, Long handlerId, String handlerName) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new BizException(404, "举报不存在"));
        if (report.getStatus() == ReportStatus.PROCESSED) {
            throw new BizException(400, "该举报已处理");
        }
        String action = request.action() == null ? "" : request.action().trim().toUpperCase();
        if (!action.equals("DISMISS") && !action.equals("DELETE_TARGET")) {
            throw new BizException(400, "处理动作只能是 DISMISS 或 DELETE_TARGET");
        }
        if (action.equals("DELETE_TARGET")) {
            if (report.getTargetType() == ReportTargetType.COMMENT) {
                commentRepository.findById(report.getTargetId()).ifPresent(commentRepository::delete);
            } else {
                messageRepository.findById(report.getTargetId()).ifPresent(messageRepository::delete);
            }
        }
        report.setStatus(ReportStatus.PROCESSED);
        report.setHandlerId(handlerId);
        report.setHandleRemark(request.handleRemark());
        report.setHandledAt(LocalDateTime.now());
        reportRepository.save(report);

        auditLogService.record(handlerId, handlerName, "HANDLE_REPORT", "REPORT", reportId,
                action + (request.handleRemark() == null ? "" : "：" + request.handleRemark()));
    }
}

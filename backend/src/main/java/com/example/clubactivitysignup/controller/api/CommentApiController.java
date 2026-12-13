package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.common.AnonymousNames;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.config.SensitiveWordFilter;
import com.example.clubactivitysignup.dto.interaction.CommentCreateRequest;
import com.example.clubactivitysignup.dto.interaction.CommentDto;
import com.example.clubactivitysignup.dto.interaction.PeerDto;
import com.example.clubactivitysignup.dto.interaction.ReportRequest;
import com.example.clubactivitysignup.entity.ActivityComment;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.repository.ActivityCommentRepository;
import com.example.clubactivitysignup.repository.UserRepository;
import com.example.clubactivitysignup.security.UserPrincipal;
import com.example.clubactivitysignup.service.InteractionService;
import com.example.clubactivitysignup.service.ModerationService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 讨论区 REST：读取公开，发表/举报需登录；输出只含匿名昵称。
 */
@RestController
public class CommentApiController {

    private final InteractionService interactionService;
    private final ActivityCommentRepository commentRepository;
    private final UserRepository userRepository;
    private final SensitiveWordFilter sensitiveWordFilter;
    private final ModerationService moderationService;

    public CommentApiController(InteractionService interactionService, ActivityCommentRepository commentRepository,
                                UserRepository userRepository, SensitiveWordFilter sensitiveWordFilter,
                                ModerationService moderationService) {
        this.interactionService = interactionService;
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
        this.sensitiveWordFilter = sensitiveWordFilter;
        this.moderationService = moderationService;
    }

    @GetMapping("/api/activities/{id}/comments")
    public ApiResponse<List<CommentDto>> list(@PathVariable Long id, Authentication authentication) {
        Long currentUserId = authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal
                ? principal.id() : null;
        return ApiResponse.ok(interactionService.comments(id).stream()
                .map(comment -> CommentDto.from(comment, currentUserId))
                .toList());
    }

    @PostMapping("/api/activities/{id}/comments")
    public ApiResponse<CommentDto> create(@PathVariable Long id,
                                          @Valid @RequestBody CommentCreateRequest request,
                                          @AuthenticationPrincipal UserPrincipal principal) {
        User user = currentUser(principal);
        sensitiveWordFilter.assertClean(request.content());
        ActivityComment comment = interactionService.addComment(id, user, request.content());
        return ApiResponse.ok(CommentDto.from(comment, user.getId()));
    }

    @PostMapping("/api/comments/{id}/report")
    public ApiResponse<Void> report(@PathVariable Long id,
                                    @Valid @RequestBody ReportRequest request,
                                    @AuthenticationPrincipal UserPrincipal principal) {
        moderationService.reportComment(id, currentUser(principal).getId(), request.reason());
        return ApiResponse.ok("举报已提交", null);
    }

    /** 供前端「私信」按钮获取内部引用，页面不显示数字。 */
    @GetMapping("/api/comments/{id}/peer")
    public ApiResponse<PeerDto> peer(@PathVariable Long id) {
        ActivityComment comment = commentRepository.findById(id)
                .orElseThrow(() -> new BizException(404, "评论不存在或已被删除"));
        Long peerId = comment.getUser().getId();
        return ApiResponse.ok(new PeerDto(peerId, AnonymousNames.of(peerId)));
    }

    private User currentUser(UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        return userRepository.findById(principal.id())
                .orElseThrow(() -> new BizException(1002, "当前用户不存在，请重新登录"));
    }
}

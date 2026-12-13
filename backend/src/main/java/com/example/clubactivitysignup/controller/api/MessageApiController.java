package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.dto.social.ConversationDto;
import com.example.clubactivitysignup.dto.social.MessageDto;
import com.example.clubactivitysignup.dto.social.MessageSendRequest;
import com.example.clubactivitysignup.security.UserPrincipal;
import com.example.clubactivitysignup.service.MessageService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 私信接口：需登录；会话与聊天记录均不含双方用户 id。
 */
@RestController
@RequestMapping("/api/messages")
public class MessageApiController {

    private final MessageService messageService;

    public MessageApiController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping
    public ApiResponse<MessageDto> send(@Valid @RequestBody MessageSendRequest request,
                                        @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(messageService.send(requireUserId(principal), request));
    }

    @GetMapping("/conversations")
    public ApiResponse<List<ConversationDto>> conversations(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(messageService.conversations(requireUserId(principal)));
    }

    @GetMapping("/{peerId}")
    public ApiResponse<List<MessageDto>> messages(@PathVariable Long peerId,
                                                  @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(messageService.messages(requireUserId(principal), peerId));
    }

    private Long requireUserId(UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        return principal.id();
    }
}

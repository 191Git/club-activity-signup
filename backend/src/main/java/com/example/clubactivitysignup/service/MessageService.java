package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.common.AnonymousNames;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.config.SensitiveWordFilter;
import com.example.clubactivitysignup.dto.social.ConversationDto;
import com.example.clubactivitysignup.dto.social.MessageDto;
import com.example.clubactivitysignup.dto.social.MessageSendRequest;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.PrivateMessage;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.repository.PrivateMessageRepository;
import com.example.clubactivitysignup.repository.UserBlockRepository;
import com.example.clubactivitysignup.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 私信业务：对方回复前只能发一条；拉黑关系双向拦截。
 */
@Service
public class MessageService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final PrivateMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ActivityRepository activityRepository;
    private final UserBlockRepository userBlockRepository;
    private final SensitiveWordFilter sensitiveWordFilter;

    public MessageService(PrivateMessageRepository messageRepository, UserRepository userRepository,
                          ActivityRepository activityRepository, UserBlockRepository userBlockRepository,
                          SensitiveWordFilter sensitiveWordFilter) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.activityRepository = activityRepository;
        this.userBlockRepository = userBlockRepository;
        this.sensitiveWordFilter = sensitiveWordFilter;
    }

    @Transactional
    public MessageDto send(Long fromId, MessageSendRequest request) {
        User from = userRepository.findById(fromId)
                .orElseThrow(() -> new BizException(401, "当前用户不存在，请重新登录"));
        User to = userRepository.findById(request.toUserId())
                .orElseThrow(() -> new BizException(400, "对方用户不存在"));
        if (from.getId().equals(to.getId())) {
            throw new BizException(400, "不能给自己发私信");
        }
        sensitiveWordFilter.assertClean(request.content());
        if (userBlockRepository.existsByBlockerIdAndBlockedId(fromId, to.getId())
                || userBlockRepository.existsByBlockerIdAndBlockedId(to.getId(), fromId)) {
            throw new BizException(400, "无法向该用户发送私信");
        }

        List<PrivateMessage> between = messageRepository.findBetween(fromId, to.getId());
        if (!between.isEmpty() && between.get(0).getFromUser().getId().equals(fromId)) {
            throw new BizException(400, "对方回复前只能发送一条私信");
        }

        Activity activity = null;
        if (request.activityId() != null) {
            activity = activityRepository.findById(request.activityId()).orElse(null);
        }
        PrivateMessage saved = messageRepository.save(
                new PrivateMessage(from, to, activity, request.content().trim(), null));
        return MessageDto.from(saved, fromId);
    }

    @Transactional(readOnly = true)
    public List<ConversationDto> conversations(Long userId) {
        List<PrivateMessage> all = messageRepository.findAllForUser(userId);
        Map<Long, PrivateMessage> latest = new LinkedHashMap<>();
        for (PrivateMessage message : all) {
            Long peer = message.getFromUser().getId().equals(userId)
                    ? message.getToUser().getId() : message.getFromUser().getId();
            latest.putIfAbsent(peer, message);
        }

        List<ConversationDto> result = new ArrayList<>();
        for (Map.Entry<Long, PrivateMessage> entry : latest.entrySet()) {
            Long peer = entry.getKey();
            PrivateMessage last = entry.getValue();
            long unread = messageRepository.countByFromUserIdAndToUserIdAndReadFalse(peer, userId);
            String content = last.getContent();
            if (content.length() > 40) {
                content = content.substring(0, 40) + "…";
            }
            boolean system = com.example.clubactivitysignup.dto.social.MessageDto.isSystemContent(last.getContent());
            result.add(new ConversationDto(
                    peer,
                    system ? "系统通知" : AnonymousNames.of(peer),
                    content,
                    last.getCreatedAt() == null ? "" : last.getCreatedAt().format(TIME),
                    unread,
                    system));
        }
        return result;
    }

    @Transactional
    public List<MessageDto> messages(Long userId, Long peerId) {
        if (peerId == null) {
            throw new BizException(400, "请选择聊天对象");
        }
        messageRepository.markRead(peerId, userId);
        return messageRepository.findBetween(userId, peerId).stream()
                .sorted((a, b) -> a.getId().compareTo(b.getId()))
                .map(message -> MessageDto.from(message, userId))
                .toList();
    }
}

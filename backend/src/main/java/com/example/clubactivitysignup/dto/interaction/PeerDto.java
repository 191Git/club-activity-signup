package com.example.clubactivitysignup.dto.interaction;

/**
 * 评论作者的内部引用：仅用于发私信，页面不展示数字。
 */
public record PeerDto(Long peerRef, String nickname) {
}

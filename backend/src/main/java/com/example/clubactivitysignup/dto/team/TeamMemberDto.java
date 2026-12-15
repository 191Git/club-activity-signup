package com.example.clubactivitysignup.dto.team;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 队伍成员：默认脱敏，仅管理员/学校/超级管理员查看时带真实姓名、学号、手机号；
 * 非管理员时三个字段为 null，并通过 NON_NULL 不参与序列化。
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TeamMemberDto(Long peerRef, String nickname, boolean captain, boolean self,
                            String realName, String studentNo, String phone) {
}

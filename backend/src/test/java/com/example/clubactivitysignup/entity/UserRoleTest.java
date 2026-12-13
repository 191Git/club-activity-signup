package com.example.clubactivitysignup.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 角色能力：超级管理员同时具备管理与审批权限。
 */
class UserRoleTest {

    @Test
    void superAdminCanManageAndApprove() {
        assertThat(UserRole.SUPER_ADMIN.canManageActivity()).isTrue();
        assertThat(UserRole.SUPER_ADMIN.canApproveActivity()).isTrue();
        assertThat(UserRole.SUPER_ADMIN.getLabel()).isEqualTo("超级管理员");
    }

    @Test
    void normalRolesKeepTheirOwnCapabilities() {
        assertThat(UserRole.ADMIN.canManageActivity()).isTrue();
        assertThat(UserRole.ADMIN.canApproveActivity()).isFalse();
        assertThat(UserRole.SCHOOL.canApproveActivity()).isTrue();
        assertThat(UserRole.SCHOOL.canManageActivity()).isFalse();
        assertThat(UserRole.STUDENT.canManageActivity()).isFalse();
        assertThat(UserRole.STUDENT.canApproveActivity()).isFalse();
    }
}

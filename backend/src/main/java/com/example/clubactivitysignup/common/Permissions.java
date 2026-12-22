package com.example.clubactivitysignup.common;

import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.TeamRecruit;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;

/**
 * 权限判定工具：把“谁能做什么”集中在一处，页面与控制层共用同一套规则。
 *
 * <pre>
 * 本类服务于遗留 Thymeleaf 页面；现行 REST + Vue 请以 UserRole.canManageActivity() /
 * UserRole.canApproveActivity()、@PreAuthorize 与前端路由 meta.roles 为准，超级管理员同时拥有
 * 管理与审批全部权限。
 *
 * 功能                    普通用户   社团管理员   学校审批员   超级管理员
 * 浏览已发布活动/搜索/统计    ✓         ✓          ✓          ✓
 * 报名 / 取消报名 / 我的报名  ✓         ✓          ✓          ✓
 * 分享活动                   ✓         ✓          ✓          ✓
 * 发布 / 加入组队招募         ✓         ✓          ✓          ✓
 * 新建活动（草稿）            ✗         ✓          ✗          ✓
 * 修改 / 删除活动            ✗         ✓          ✗          ✓
 * 提交学校审批 / 撤回         ✗         ✓          ✗          ✓
 * 发布上线（审批通过后）       ✗         ✓          ✗          ✓
 * 学校审批（通过 / 驳回）      ✗         ✗          ✓          ✓
 * </pre>
 */
public final class Permissions {

    private Permissions() {
    }

    public static boolean isLoggedIn(User user) {
        return user != null;
    }

    public static boolean isAdmin(User user) {
        return user != null && user.getRole() == UserRole.ADMIN;
    }

    public static boolean isSchool(User user) {
        return user != null && user.getRole() == UserRole.SCHOOL;
    }

    public static boolean isStudent(User user) {
        return user == null || user.getRole() == UserRole.STUDENT;
    }

    /** 新建 / 修改 / 删除 / 提交审批 / 发布活动：仅社团管理员。 */
    public static boolean canManageActivity(User user) {
        return isAdmin(user);
    }

    /** 学校审批：仅学校审批员。 */
    public static boolean canApproveActivity(User user) {
        return isSchool(user);
    }

    /** 数据看板：仅平台管理人员（社团管理员 / 学校审批员）可看。 */
    public static boolean canViewStats(User user) {
        return isAdmin(user) || isSchool(user);
    }

    /** 能否查看未发布的活动详情（管理员与学校审批员可以预览）。 */
    public static boolean canPreviewUnpublished(User user) {
        return isAdmin(user) || isSchool(user);
    }

    /** 能否编辑该活动（需管理员且当前状态允许编辑）。 */
    public static boolean canEditActivity(User user, Activity activity) {
        return isAdmin(user) && activity.getApprovalStatus().isEditable();
    }

    /** 能否删除该活动（管理员，且不处于待审批状态）。 */
    public static boolean canDeleteActivity(User user, Activity activity) {
        return isAdmin(user) && activity.getApprovalStatus() != com.example.clubactivitysignup.entity.ApprovalStatus.PENDING;
    }

    /** 能否发布组队招募：登录用户即可。 */
    public static boolean canCreateTeam(User user) {
        return isLoggedIn(user);
    }

    /** 能否管理某条组队招募：队长本人或管理员。 */
    public static boolean canManageTeam(User user, TeamRecruit recruit) {
        if (user == null || recruit == null) {
            return false;
        }
        return isAdmin(user) || recruit.getCaptain().getId().equals(user.getId());
    }

    /** 角色文案。 */
    public static String roleLabel(User user) {
        return user == null ? "游客" : user.getRole().getLabel();
    }
}

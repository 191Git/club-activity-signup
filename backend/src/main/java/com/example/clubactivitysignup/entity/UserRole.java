package com.example.clubactivitysignup.entity;

/**
 * 用户角色与权限划分。
 * <ul>
 *   <li>STUDENT 普通用户：浏览已发布活动、报名、取消报名、发布/加入组队招募</li>
 *   <li>ADMIN 社团管理员：创建活动 → 提交学校审批 → 审批通过后发布，并可修改/删除活动</li>
 *   <li>SCHOOL 学校审批员：审批管理员提交的活动（通过 / 驳回），不能修改活动内容</li>
 *   <li>SUPER_ADMIN 超级管理员：拥有管理与审批的全部权限</li>
 * </ul>
 */
public enum UserRole {

    STUDENT("普通用户", "role-student"),
    ADMIN("社团管理员", "role-admin"),
    SCHOOL("学校审批员", "role-school"),
    SUPER_ADMIN("超级管理员", "role-super");

    private final String label;
    private final String cssClass;

    UserRole(String label, String cssClass) {
        this.label = label;
        this.cssClass = cssClass;
    }

    public String getLabel() {
        return label;
    }

    public String getCssClass() {
        return cssClass;
    }

    /** 是否能创建 / 修改 / 删除 / 发布活动。 */
    public boolean canManageActivity() {
        return this == ADMIN || this == SUPER_ADMIN;
    }

    /** 是否能进行学校审批。 */
    public boolean canApproveActivity() {
        return this == SCHOOL || this == SUPER_ADMIN;
    }
}

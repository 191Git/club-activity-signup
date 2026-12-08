package com.example.clubactivitysignup.entity;

/**
 * 活动的审批 / 发布状态。
 * <p>完整流程：DRAFT（草稿）→ PENDING（待学校审批）→ APPROVED（学校已通过）→ PUBLISHED（管理员发布上线）。
 * 学校驳回则进入 REJECTED，管理员修改后可重新提交。</p>
 */
public enum ApprovalStatus {

    DRAFT("草稿", "ap-draft", "仅管理员可见，可继续编辑"),
    PENDING("待学校审批", "ap-pending", "已提交学校，等待审批结果"),
    APPROVED("已通过待发布", "ap-approved", "学校已通过，等待管理员点击发布"),
    REJECTED("已驳回", "ap-rejected", "学校驳回，修改后可重新提交"),
    PUBLISHED("已发布", "ap-published", "已上线，学生可浏览与报名");

    private final String label;
    private final String cssClass;
    private final String hint;

    ApprovalStatus(String label, String cssClass, String hint) {
        this.label = label;
        this.cssClass = cssClass;
        this.hint = hint;
    }

    public String getLabel() {
        return label;
    }

    public String getCssClass() {
        return cssClass;
    }

    public String getHint() {
        return hint;
    }

    /** 是否对学生公开。 */
    public boolean isPubliclyVisible() {
        return this == PUBLISHED;
    }

    /** 待审批期间不允许修改，避免审批内容与展示内容不一致。 */
    public boolean isEditable() {
        return this != PENDING;
    }

    /** 可以提交审批的状态。 */
    public boolean canSubmit() {
        return this == DRAFT || this == REJECTED;
    }

    /** 可以发布的状态（必须已通过学校审批）。 */
    public boolean canPublish() {
        return this == APPROVED;
    }

    /** 可以撤回审批的状态。 */
    public boolean canWithdraw() {
        return this == PENDING;
    }
}

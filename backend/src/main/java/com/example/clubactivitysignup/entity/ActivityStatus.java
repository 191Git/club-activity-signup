package com.example.clubactivitysignup.entity;

/**
 * 活动状态。
 */
public enum ActivityStatus {

    NOT_STARTED("报名中", "status-pending"),
    ONGOING("进行中", "status-going"),
    FINISHED("已结束", "status-done"),
    CANCELLED("已取消", "status-cancelled");

    private final String label;
    private final String cssClass;

    ActivityStatus(String label, String cssClass) {
        this.label = label;
        this.cssClass = cssClass;
    }

    public String getLabel() {
        return label;
    }

    public String getCssClass() {
        return cssClass;
    }

    /** 是否还能报名。 */
    public boolean isSignupOpen() {
        return this == NOT_STARTED || this == ONGOING;
    }
}

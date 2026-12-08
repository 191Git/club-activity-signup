package com.example.clubactivitysignup.entity;

/**
 * 组队招募状态。
 */
public enum TeamStatus {

    OPEN("招募中", "team-open"),
    FULL("已满员", "team-full"),
    CLOSED("已关闭", "team-closed");

    private final String label;
    private final String cssClass;

    TeamStatus(String label, String cssClass) {
        this.label = label;
        this.cssClass = cssClass;
    }

    public String getLabel() {
        return label;
    }

    public String getCssClass() {
        return cssClass;
    }
}

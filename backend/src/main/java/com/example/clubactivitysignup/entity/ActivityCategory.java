package com.example.clubactivitysignup.entity;

/**
 * 活动分类。
 */
public enum ActivityCategory {

    LECTURE("学术讲座"),
    ARTS("文体艺术"),
    SPORTS("体育竞技"),
    VOLUNTEER("志愿服务"),
    CONTEST("竞赛比拼"),
    RECRUIT("社团纳新"),
    OTHER("其他");

    private final String label;

    ActivityCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

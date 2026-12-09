package com.example.clubactivitysignup.dto;

/**
 * 分类统计项：某个分类下的活动数量与占比。
 */
public class CategoryStat {

    private final String label;
    private final long count;
    private final int percent;

    public CategoryStat(String label, long count, int percent) {
        this.label = label;
        this.count = count;
        this.percent = percent;
    }

    public String getLabel() {
        return label;
    }

    public long getCount() {
        return count;
    }

    public int getPercent() {
        return percent;
    }
}

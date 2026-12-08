package com.example.clubactivitysignup.dto;

/**
 * 热门活动统计项：某活动及其报名人数。
 */
public class TopActivity {

    private final Long activityId;
    private final String title;
    private final String organizer;
    private final String categoryLabel;
    private final long registrations;
    private final int capacity;

    public TopActivity(Long activityId, String title, String organizer, String categoryLabel,
                       long registrations, int capacity) {
        this.activityId = activityId;
        this.title = title;
        this.organizer = organizer;
        this.categoryLabel = categoryLabel;
        this.registrations = registrations;
        this.capacity = capacity;
    }

    public Long getActivityId() {
        return activityId;
    }

    public String getTitle() {
        return title;
    }

    public String getOrganizer() {
        return organizer;
    }

    public String getCategoryLabel() {
        return categoryLabel;
    }

    public long getRegistrations() {
        return registrations;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getPercent() {
        if (capacity <= 0) {
            return 0;
        }
        return (int) Math.min(100, Math.round(registrations * 100.0 / capacity));
    }
}

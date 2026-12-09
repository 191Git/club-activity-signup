package com.example.clubactivitysignup.entity;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 活动实体的纯单元测试：不依赖 Spring 容器与数据库，验证名额与状态相关计算。
 */
class ActivityTest {

    private Activity buildActivity(int capacity, int registeredCount) {
        Activity activity = new Activity();
        activity.setId(1L);
        activity.setTitle("测试活动");
        activity.setCategory(ActivityCategory.LECTURE);
        activity.setOrganizer("测试社团");
        activity.setLocation("测试教室");
        activity.setStartTime(LocalDateTime.of(2026, 5, 1, 9, 0));
        activity.setEndTime(LocalDateTime.of(2026, 5, 1, 12, 0));
        activity.setCapacity(capacity);
        activity.setStatus(ActivityStatus.NOT_STARTED);
        activity.setRegisteredCount(registeredCount);
        return activity;
    }

    @Test
    @DisplayName("剩余名额 = 人数上限 - 已报名人数")
    void remainingSeats() {
        assertEquals(40, buildActivity(60, 20).getRemainingSeats());
        assertEquals(0, buildActivity(60, 60).getRemainingSeats());
    }

    @Test
    @DisplayName("超额报名时剩余名额不会出现负数")
    void remainingSeatsNeverNegative() {
        assertEquals(0, buildActivity(10, 25).getRemainingSeats());
    }

    @Test
    @DisplayName("名额是否已满")
    void fullFlag() {
        assertTrue(buildActivity(10, 10).isFull());
        assertFalse(buildActivity(10, 9).isFull());
    }

    @Test
    @DisplayName("报名进度百分比封顶 100")
    void occupancyPercent() {
        assertEquals(50, buildActivity(100, 50).getOccupancyPercent());
        assertEquals(100, buildActivity(10, 30).getOccupancyPercent());
        assertEquals(0, buildActivity(0, 0).getOccupancyPercent());
    }

    @Test
    @DisplayName("只有报名中 / 进行中的活动允许报名")
    void signupOpenStatus() {
        assertTrue(ActivityStatus.NOT_STARTED.isSignupOpen());
        assertTrue(ActivityStatus.ONGOING.isSignupOpen());
        assertFalse(ActivityStatus.FINISHED.isSignupOpen());
        assertFalse(ActivityStatus.CANCELLED.isSignupOpen());
    }

    @Test
    @DisplayName("分类与状态的中文标签")
    void labels() {
        assertEquals("志愿服务", ActivityCategory.VOLUNTEER.getLabel());
        assertEquals("报名中", ActivityStatus.NOT_STARTED.getLabel());
        assertEquals("已取消", ActivityStatus.CANCELLED.getLabel());
    }

    @Test
    @DisplayName("时间展示格式")
    void timeText() {
        Activity activity = buildActivity(10, 0);
        assertEquals("2026-05-01 09:00", activity.getStartTimeText());
        assertEquals("05-01 09:00", activity.getShortStartTime());
        assertEquals(1, activity.getMonthDay());
        assertEquals("5月", activity.getMonthText());
    }
}

package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.dto.CategoryStat;
import com.example.clubactivitysignup.dto.StatsOverview;
import com.example.clubactivitysignup.dto.TopActivity;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityCategory;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.entity.ApprovalStatus;
import com.example.clubactivitysignup.entity.Registration;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.repository.RegistrationRepository;
import com.example.clubactivitysignup.repository.TeamRecruitRepository;
import com.example.clubactivitysignup.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据统计业务层：只统计「已发布」的活动，避免把草稿/待审批数据算进看板。
 */
@Service
@Transactional(readOnly = true)
public class StatsService {

    private final ActivityRepository activityRepository;
    private final RegistrationRepository registrationRepository;
    private final UserRepository userRepository;
    private final TeamRecruitRepository teamRecruitRepository;

    public StatsService(ActivityRepository activityRepository,
                        RegistrationRepository registrationRepository,
                        UserRepository userRepository,
                        TeamRecruitRepository teamRecruitRepository) {
        this.activityRepository = activityRepository;
        this.registrationRepository = registrationRepository;
        this.userRepository = userRepository;
        this.teamRecruitRepository = teamRecruitRepository;
    }

    public StatsOverview overview() {
        long publishedCount = activityRepository.countByApprovalStatusAndStatusNot(
                ApprovalStatus.PUBLISHED, ActivityStatus.CANCELLED);
        long openCount = activityServiceOpenCount();
        long registrationCount = registrationRepository.countByActivity_ApprovalStatus(ApprovalStatus.PUBLISHED);
        long userCount = userRepository.count();
        long pendingCount = activityRepository.countByApprovalStatus(ApprovalStatus.PENDING);
        long teamCount = teamRecruitRepository.countByStatus(com.example.clubactivitysignup.entity.TeamStatus.OPEN);

        List<CategoryStat> categoryStats = new ArrayList<>();
        for (Object[] row : activityRepository.countGroupByCategory(
                ApprovalStatus.PUBLISHED, ActivityStatus.CANCELLED)) {
            ActivityCategory category = (ActivityCategory) row[0];
            long count = ((Number) row[1]).longValue();
            int percent = publishedCount == 0 ? 0 : (int) Math.round(count * 100.0 / publishedCount);
            categoryStats.add(new CategoryStat(category.getLabel(), count, percent));
        }

        List<TopActivity> topActivities = new ArrayList<>();
        for (Object[] row : registrationRepository.findTopActivitiesByRegistrations(
                ApprovalStatus.PUBLISHED, PageRequest.of(0, 6))) {
            Activity activity = (Activity) row[0];
            long count = ((Number) row[1]).longValue();
            topActivities.add(new TopActivity(activity.getId(), activity.getTitle(), activity.getOrganizer(),
                    activity.getCategory() == null ? "未分类" : activity.getCategory().getLabel(),
                    count, activity.getCapacity() == null ? 0 : activity.getCapacity()));
        }

        List<Registration> recent = registrationRepository.findRecent(ApprovalStatus.PUBLISHED,
                PageRequest.of(0, 8));

        return new StatsOverview(publishedCount, openCount, registrationCount, userCount,
                pendingCount, teamCount, categoryStats, topActivities, recent);
    }

    private long activityServiceOpenCount() {
        return activityRepository.countByApprovalStatusAndStatus(
                ApprovalStatus.PUBLISHED, com.example.clubactivitysignup.entity.ActivityStatus.NOT_STARTED)
                + activityRepository.countByApprovalStatusAndStatus(
                ApprovalStatus.PUBLISHED, com.example.clubactivitysignup.entity.ActivityStatus.ONGOING);
    }
}

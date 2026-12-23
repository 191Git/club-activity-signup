package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityCategory;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.entity.ApprovalStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 活动数据访问层。
 */
public interface ActivityRepository extends JpaRepository<Activity, Long>, JpaSpecificationExecutor<Activity> {

    long countByStatus(ActivityStatus status);

    long countByApprovalStatus(ApprovalStatus approvalStatus);

    long countByApprovalStatusAndStatus(ApprovalStatus approvalStatus, ActivityStatus status);

    /** 已发布且未取消的活动数（与活动广场可见口径一致）。 */
    long countByApprovalStatusAndStatusNot(ApprovalStatus approvalStatus, ActivityStatus status);

    long countByCategory(ActivityCategory category);

    long countByStartTimeAfter(LocalDateTime time);

    /** 首页推荐：已发布且即将开始的活动。 */
    List<Activity> findTop4ByApprovalStatusAndStatusInAndStartTimeAfterOrderByStartTimeAsc(
            ApprovalStatus approvalStatus, List<ActivityStatus> statuses, LocalDateTime time);

    /** 首页「正在报名」：已发布、报名中且尚未开始的活动。 */
    List<Activity> findByApprovalStatusAndStatusAndStartTimeAfterOrderByStartTimeAsc(
            ApprovalStatus approvalStatus, ActivityStatus status, LocalDateTime time, Pageable pageable);

    /** 首页「往期活动」：已发布且开始时间已过的活动，最近结束的在前。 */
    List<Activity> findByApprovalStatusAndStartTimeBeforeOrderByStartTimeDesc(
            ApprovalStatus approvalStatus, LocalDateTime time, Pageable pageable);

    /** 学校审批中心：待审批列表（先提交的排前面）。 */
    List<Activity> findByApprovalStatusOrderBySubmittedAtAsc(ApprovalStatus approvalStatus);

    /** 学校审批中心：已处理列表。 */
    List<Activity> findByApprovalStatusInOrderByApprovedAtDesc(List<ApprovalStatus> statuses);

    /** 活动管理：全部状态，最近更新在前。 */
    List<Activity> findAllByOrderByCreatedAtDesc();

    /** 已发布且未取消活动的分类分布：[分类, 数量]。 */
    @Query("select a.category, count(a) from Activity a where a.approvalStatus = :approval and a.status <> :excludedStatus group by a.category order by count(a) desc")
    List<Object[]> countGroupByCategory(@Param("approval") ApprovalStatus approval,
                                        @Param("excludedStatus") ActivityStatus excludedStatus);

    /** 该管理员创建的活动。 */
    List<Activity> findByApplicantIdOrderByCreatedAtDesc(Long applicantId);

    /** 浏览次数 +1（不做实体加载，避免并发覆盖）。 */
    @Modifying
    @Query("update Activity a set a.viewCount = a.viewCount + 1 where a.id = :id")
    int incrementViewCount(@Param("id") Long id);
}

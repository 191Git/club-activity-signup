package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.common.FileStorageService;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityAttachment;
import com.example.clubactivitysignup.entity.ActivityCategory;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.entity.ApprovalStatus;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.repository.ActivityAttachmentRepository;
import com.example.clubactivitysignup.repository.ActivityCelebrationRepository;
import com.example.clubactivitysignup.repository.ActivityCommentRepository;
import com.example.clubactivitysignup.repository.ActivityEvaluationRepository;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.repository.ActivityWishRepository;
import com.example.clubactivitysignup.repository.PrivateMessageRepository;
import com.example.clubactivitysignup.repository.TeamMemberRepository;
import com.example.clubactivitysignup.repository.TeamRecruitRepository;
import com.example.clubactivitysignup.repository.RegistrationRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 活动业务层：公开查询、管理端查询，以及「草稿 → 学校审批 → 发布」的状态流转。
 */
@Service
@Transactional(readOnly = true)
public class ActivityService {

    private static final Logger log = LoggerFactory.getLogger(ActivityService.class);

    private final ActivityRepository activityRepository;
    private final RegistrationRepository registrationRepository;
    private final ActivityWishRepository wishRepository;
    private final ActivityCelebrationRepository celebrationRepository;
    private final ActivityCommentRepository commentRepository;
    private final ActivityEvaluationRepository evaluationRepository;
    private final ActivityAttachmentRepository attachmentRepository;
    private final PrivateMessageRepository privateMessageRepository;
    private final TeamRecruitRepository teamRecruitRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final FileStorageService fileStorageService;

    public ActivityService(ActivityRepository activityRepository,
                           RegistrationRepository registrationRepository,
                           ActivityWishRepository wishRepository,
                           ActivityCelebrationRepository celebrationRepository,
                           ActivityCommentRepository commentRepository,
                           ActivityEvaluationRepository evaluationRepository,
                           ActivityAttachmentRepository attachmentRepository,
                           PrivateMessageRepository privateMessageRepository,
                           TeamRecruitRepository teamRecruitRepository,
                           TeamMemberRepository teamMemberRepository,
                           FileStorageService fileStorageService) {
        this.activityRepository = activityRepository;
        this.registrationRepository = registrationRepository;
        this.wishRepository = wishRepository;
        this.celebrationRepository = celebrationRepository;
        this.commentRepository = commentRepository;
        this.evaluationRepository = evaluationRepository;
        this.attachmentRepository = attachmentRepository;
        this.privateMessageRepository = privateMessageRepository;
        this.teamRecruitRepository = teamRecruitRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.fileStorageService = fileStorageService;
    }

    // ---------------- 查询 ----------------

    /** 学生端：只返回已发布的活动。 */
    public Page<Activity> searchPublished(String keyword, ActivityCategory category, ActivityStatus status,
                                          int page, int size) {
        return search(keyword, category, status, true, page, size);
    }

    /** 管理端：返回全部状态（含草稿、待审批、已驳回）。 */
    public Page<Activity> searchForManagement(String keyword, ActivityStatus status, int page, int size) {
        return search(keyword, null, status, false, page, size);
    }

    private Page<Activity> search(String keyword, ActivityCategory category, ActivityStatus status,
                                  boolean publishedOnly, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), size,
                Sort.by(Sort.Direction.ASC, "startTime").and(Sort.by(Sort.Direction.ASC, "id")));

        Specification<Activity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (publishedOnly) {
                predicates.add(cb.equal(root.get("approvalStatus"), ApprovalStatus.PUBLISHED));
                predicates.add(cb.notEqual(root.get("status"), ActivityStatus.CANCELLED));
            }
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("title"), like),
                        cb.like(root.get("organizer"), like),
                        cb.like(root.get("location"), like)));
            }
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Activity> result = activityRepository.findAll(spec, pageable);
        result.getContent().forEach(this::fillRegisteredCount);
        return result;
    }

    /** 首页推荐：已发布且即将开始。 */
    public List<Activity> upcoming(int limit) {
        List<Activity> list = activityRepository
                .findTop4ByApprovalStatusAndStatusInAndStartTimeAfterOrderByStartTimeAsc(
                        ApprovalStatus.PUBLISHED,
                        List.of(ActivityStatus.NOT_STARTED, ActivityStatus.ONGOING),
                        LocalDateTime.now());
        list.forEach(this::fillRegisteredCount);
        return list.stream().limit(limit).toList();
    }

    public Optional<Activity> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        Optional<Activity> activity = activityRepository.findById(id);
        activity.ifPresent(this::fillRegisteredCount);
        return activity;
    }

    public List<Activity> findAllForManagement() {
        List<Activity> list = activityRepository.findAllByOrderByCreatedAtDesc();
        list.forEach(this::fillRegisteredCount);
        return list;
    }

    public List<Activity> findPending() {
        List<Activity> list = activityRepository.findByApprovalStatusOrderBySubmittedAtAsc(ApprovalStatus.PENDING);
        list.forEach(this::fillRegisteredCount);
        return list;
    }

    public List<Activity> findProcessed() {
        List<Activity> list = activityRepository.findByApprovalStatusInOrderByApprovedAtDesc(
                List.of(ApprovalStatus.APPROVED, ApprovalStatus.PUBLISHED, ApprovalStatus.REJECTED));
        list.forEach(this::fillRegisteredCount);
        return list;
    }

    // ---------------- 写操作 ----------------

    /** 管理员新建活动：落库即为草稿。 */
    @Transactional
    public Activity create(Activity form, User applicant) {
        form.setId(null);
        form.setApplicant(applicant);
        form.setApprovalStatus(ApprovalStatus.DRAFT);
        form.setApprovalRemark(null);
        form.setSubmittedAt(null);
        form.setApprovedAt(null);
        form.setPublishedAt(null);
        form.setCreatedAt(LocalDateTime.now());
        form.setUpdatedAt(null);
        if (form.getStatus() == null) {
            form.setStatus(ActivityStatus.NOT_STARTED);
        }
        return activityRepository.save(form);
    }

    /** 修改活动：待审批期间不允许修改，其他状态可改（已发布活动改完仍保持发布）。 */
    @Transactional
    public Activity update(Long id, Activity form) {
        Activity activity = activityRepository.findById(id)
                .orElseThrow(() -> new BusinessException("要修改的活动不存在，可能已被删除"));
        if (!activity.getApprovalStatus().isEditable()) {
            throw new BusinessException("该活动正在等待学校审批，请先撤回后再修改");
        }

        activity.setTitle(form.getTitle());
        activity.setCategory(form.getCategory());
        activity.setOrganizer(form.getOrganizer());
        activity.setLocation(form.getLocation());
        activity.setStartTime(form.getStartTime());
        activity.setEndTime(form.getEndTime());
        activity.setCapacity(form.getCapacity());
        activity.setStatus(form.getStatus());
        activity.setDescription(form.getDescription());
        activity.setCollege(form.getCollege());
        activity.setLeaders(form.getLeaders());
        activity.setCoverUrl(form.getCoverUrl());
        activity.setStampUrl(form.getStampUrl());
        activity.setAllowTeam(form.isAllowTeam());
        activity.setUpdatedAt(LocalDateTime.now());
        return activityRepository.save(activity);
    }

    /** 删除活动（连带报名记录）。待审批状态不允许删除。 */
    @Transactional
    public void delete(Long id) {
        Activity activity = activityRepository.findById(id)
                .orElseThrow(() -> new BusinessException("要删除的活动不存在，可能已被删除"));
        if (activity.getApprovalStatus() == ApprovalStatus.PENDING) {
            throw new BusinessException("该活动正在等待学校审批，请先撤回后再删除");
        }
        // 先清理所有引用该活动的子数据，避免外键约束导致删除失败
        teamRecruitRepository.findByActivityIdOrderByCreatedAtDesc(id)
                .forEach(team -> teamMemberRepository.deleteByRecruitId(team.getId()));
        teamRecruitRepository.deleteByActivityId(id);
        wishRepository.deleteByActivityId(id);
        celebrationRepository.deleteByActivityId(id);
        commentRepository.deleteByActivityId(id);
        evaluationRepository.deleteByActivityId(id);
        privateMessageRepository.deleteByActivityId(id);
        attachmentRepository.findByActivityIdOrderByUploadedAtDesc(id)
                .forEach(attachment -> fileStorageService.delete(attachment.getStoredName()));
        attachmentRepository.deleteByActivityId(id);
        registrationRepository.deleteByActivityId(id);
        deleteStoredFile(activity.getCoverUrl());
        deleteStoredFile(activity.getStampUrl());
        activityRepository.deleteById(id);
    }

    /** 删除活动封面 / 盖章图对应的落盘文件（仅限 /uploads/ 路径）。 */
    private void deleteStoredFile(String url) {
        if (!StringUtils.hasText(url) || !url.startsWith("/uploads/")) {
            return;
        }
        fileStorageService.delete(url.substring("/uploads/".length()));
    }

    /** 提交学校审批。 */
    @Transactional
    public Activity submit(Long id) {
        Activity activity = require(id);
        if (!activity.getApprovalStatus().canSubmit()) {
            throw new BusinessException("当前状态（" + activity.getApprovalStatus().getLabel() + "）不能提交审批");
        }
        activity.setApprovalStatus(ApprovalStatus.PENDING);
        activity.setSubmittedAt(LocalDateTime.now());
        activity.setApprovalRemark(null);
        return activityRepository.save(activity);
    }

    /** 撤回审批申请。 */
    @Transactional
    public Activity withdraw(Long id) {
        Activity activity = require(id);
        if (!activity.getApprovalStatus().canWithdraw()) {
            throw new BusinessException("只有待审批状态可以撤回");
        }
        activity.setApprovalStatus(ApprovalStatus.DRAFT);
        activity.setSubmittedAt(null);
        return activityRepository.save(activity);
    }

    /** 学校审批通过。 */
    @Transactional
    public Activity approve(Long id, String remark) {
        Activity activity = require(id);
        if (activity.getApprovalStatus() != ApprovalStatus.PENDING) {
            throw new BusinessException("只有待审批的活动可以审批通过");
        }
        log.info("学校审批通过 activityId={} title={}", activity.getId(), activity.getTitle());
        activity.setApprovalStatus(ApprovalStatus.APPROVED);
        activity.setApprovedAt(LocalDateTime.now());
        activity.setApprovalRemark(StringUtils.hasText(remark) ? remark.trim() : "学校审批通过");
        return activityRepository.save(activity);
    }

    /** 学校驳回。 */
    @Transactional
    public Activity reject(Long id, String remark) {
        Activity activity = require(id);
        if (activity.getApprovalStatus() != ApprovalStatus.PENDING) {
            throw new BusinessException("只有待审批的活动可以驳回");
        }
        log.info("学校驳回 activityId={} title={} reason={}", activity.getId(), activity.getTitle(), remark);
        activity.setApprovalStatus(ApprovalStatus.REJECTED);
        activity.setApprovedAt(LocalDateTime.now());
        activity.setApprovalRemark(StringUtils.hasText(remark) ? remark.trim() : "学校驳回，请修改后重新提交");
        return activityRepository.save(activity);
    }

    /** 管理员发布上线（必须已通过学校审批）。 */
    @Transactional
    public Activity publish(Long id) {
        Activity activity = require(id);
        if (!activity.getApprovalStatus().canPublish()) {
            throw new BusinessException("只有学校审批通过的活动才能发布");
        }
        log.info("活动发布 activityId={} title={}", activity.getId(), activity.getTitle());
        activity.setApprovalStatus(ApprovalStatus.PUBLISHED);
        activity.setPublishedAt(LocalDateTime.now());
        if (activity.getStatus() == null) {
            activity.setStatus(ActivityStatus.NOT_STARTED);
        }
        return activityRepository.save(activity);
    }

    private Activity require(Long id) {
        return activityRepository.findById(id)
                .orElseThrow(() -> new BusinessException("活动不存在，可能已被删除"));
    }

    /** 填充已报名人数与期待人数（模板展示与热度计算用）。 */
    public Activity fillRegisteredCount(Activity activity) {
        if (activity != null && activity.getId() != null) {
            activity.setRegisteredCount((int) registrationRepository.countByActivityId(activity.getId()));
            activity.setWishCount((int) wishRepository.countByActivityId(activity.getId()));
        }
        return activity;
    }

    // ---------------- 首页区块 / 浏览数 ----------------

    /** 首页「正在报名」：已发布、报名中且尚未开始的活动。 */
    public List<Activity> ongoingSignups(int limit) {
        List<Activity> list = activityRepository
                .findByApprovalStatusAndStatusAndStartTimeAfterOrderByStartTimeAsc(
                        ApprovalStatus.PUBLISHED, ActivityStatus.NOT_STARTED,
                        LocalDateTime.now(), PageRequest.of(0, limit));
        list.forEach(this::fillRegisteredCount);
        return list;
    }

    /** 首页「往期活动」：已发布且已经开始过的活动。 */
    public List<Activity> pastActivities(int limit) {
        List<Activity> list = activityRepository
                .findByApprovalStatusAndStartTimeBeforeOrderByStartTimeDesc(
                        ApprovalStatus.PUBLISHED, LocalDateTime.now(), PageRequest.of(0, limit));
        list.forEach(this::fillRegisteredCount);
        return list;
    }

    /** 浏览次数 +1（详情页停留 5 秒后由前端触发）。 */
    @Transactional
    public void addView(Long id) {
        activityRepository.incrementViewCount(id);
    }

    // ---------------- 统计 ----------------

    public long countPublished() {
        return activityRepository.countByApprovalStatus(ApprovalStatus.PUBLISHED);
    }

    public long countOpenPublished() {
        return activityRepository.countByApprovalStatusAndStatus(ApprovalStatus.PUBLISHED, ActivityStatus.NOT_STARTED)
                + activityRepository.countByApprovalStatusAndStatus(ApprovalStatus.PUBLISHED, ActivityStatus.ONGOING);
    }

    public long countPending() {
        return activityRepository.countByApprovalStatus(ApprovalStatus.PENDING);
    }

    public long countAllForManagement() {
        return activityRepository.count();
    }
}

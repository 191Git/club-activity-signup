package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.Registration;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.repository.RegistrationRepository;
import com.example.clubactivitysignup.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 报名业务层：报名校验、取消报名、报名名单查询。
 */
@Service
@Transactional(readOnly = true)
public class RegistrationService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationService.class);

    private final RegistrationRepository registrationRepository;
    private final ActivityRepository activityRepository;
    private final UserRepository userRepository;

    public RegistrationService(RegistrationRepository registrationRepository,
                               ActivityRepository activityRepository,
                               UserRepository userRepository) {
        this.registrationRepository = registrationRepository;
        this.activityRepository = activityRepository;
        this.userRepository = userRepository;
    }

    /**
     * 报名：校验活动是否已发布、状态是否允许、是否重复报名、名额是否已满。
     */
    @Transactional
    public Registration signup(Long activityId, Long userId, String remark) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new BusinessException("活动不存在，可能已被删除"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("登录状态已失效，请重新登录"));

        if (!activity.isPublished()) {
            throw new BusinessException("该活动尚未发布，暂不能报名");
        }
        if (activity.getStatus() == null || !activity.getStatus().isSignupOpen()) {
            throw new BusinessException("「" + activity.getTitle() + "」当前不接受报名");
        }
        if (registrationRepository.existsByActivityIdAndUserId(activityId, userId)) {
            throw new BusinessException("你已经报名过「" + activity.getTitle() + "」，无需重复报名");
        }
        long registered = registrationRepository.countByActivityId(activityId);
        if (activity.getCapacity() != null && registered >= activity.getCapacity()) {
            throw new BusinessException("「" + activity.getTitle() + "」名额已满（上限 " + activity.getCapacity() + " 人）");
        }

        String trimmed = (remark == null || remark.isBlank()) ? null : remark.trim();
        log.info("活动报名 activityId={} userId={}", activityId, userId);
        return registrationRepository.save(new Registration(activity, user, trimmed));
    }

    /** 取消报名：仅本人或管理员可操作。 */
    @Transactional
    public Registration cancel(Long registrationId, Long userId, boolean admin) {
        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new BusinessException("报名记录不存在，可能已被取消"));
        if (!admin && !registration.getUser().getId().equals(userId)) {
            throw new BusinessException("只能取消本人的报名记录");
        }
        registrationRepository.delete(registration);
        log.info("取消报名 registrationId={} activityId={} userId={}",
                registrationId,
                registration.getActivity() == null ? null : registration.getActivity().getId(),
                userId);
        return registration;
    }

    /** 按 id 查询报名记录（REST 越权判断用，不改动报名/取消逻辑）。 */
    public Optional<Registration> findById(Long registrationId) {
        if (registrationId == null) {
            return Optional.empty();
        }
        return registrationRepository.findById(registrationId);
    }

    public List<Registration> findByUser(Long userId) {
        return registrationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<Registration> findByActivity(Long activityId) {
        return registrationRepository.findByActivityIdOrderByCreatedAtAsc(activityId);
    }

    public long countByUser(Long userId) {
        return registrationRepository.countByUserId(userId);
    }

    public boolean exists(Long activityId, Long userId) {
        if (activityId == null || userId == null) {
            return false;
        }
        return registrationRepository.existsByActivityIdAndUserId(activityId, userId);
    }

    public Optional<Registration> findByActivityAndUser(Long activityId, Long userId) {
        if (activityId == null || userId == null) {
            return Optional.empty();
        }
        return registrationRepository.findByActivityIdAndUserId(activityId, userId);
    }
}

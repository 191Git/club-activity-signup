package com.example.clubactivitysignup.controller.api;

import com.example.clubactivitysignup.common.ApiResponse;
import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.dto.team.TeamDetailDto;
import com.example.clubactivitysignup.dto.team.TeamCreateRequest;
import com.example.clubactivitysignup.dto.team.TeamJoinResponse;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.ActivityStatus;
import com.example.clubactivitysignup.entity.ApprovalStatus;
import com.example.clubactivitysignup.entity.TeamRecruit;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;
import com.example.clubactivitysignup.repository.ActivityRepository;
import com.example.clubactivitysignup.repository.RegistrationRepository;
import com.example.clubactivitysignup.repository.UserRepository;
import com.example.clubactivitysignup.security.UserPrincipal;
import com.example.clubactivitysignup.service.TeamService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 组队 REST 接口：公开列表/详情、登录加入（联动报名）、管理员删队。
 */
@RestController
public class TeamApiController {

    private final TeamService teamService;
    private final UserRepository userRepository;
    private final RegistrationRepository registrationRepository;
    private final ActivityRepository activityRepository;

    public TeamApiController(TeamService teamService, UserRepository userRepository,
                             RegistrationRepository registrationRepository,
                             ActivityRepository activityRepository) {
        this.teamService = teamService;
        this.userRepository = userRepository;
        this.registrationRepository = registrationRepository;
        this.activityRepository = activityRepository;
    }

    @GetMapping("/api/teams")
    public ApiResponse<List<TeamDetailDto>> list(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "50") int size,
                                                 @AuthenticationPrincipal UserPrincipal principal) {
        Long currentUserId = principal == null ? null : principal.id();
        boolean staff = isStaff(principal);
        return ApiResponse.ok(teamService.list(Math.max(page, 0), Math.min(Math.max(size, 1), 100))
                .getContent().stream()
                .filter(team -> team.getActivity() != null && team.getActivity().isPublished())
                .map(team -> teamService.detailOf(team, currentUserId, false, staff))
                .toList());
    }

    @GetMapping("/api/teams/{id}")
    public ApiResponse<TeamDetailDto> detail(@PathVariable Long id,
                                             @AuthenticationPrincipal UserPrincipal principal) {
        Long currentUserId = principal == null ? null : principal.id();
        return ApiResponse.ok(teamService.detailOf(teamService.requireTeam(id), currentUserId, true, isStaff(principal)));
    }

    @PostMapping("/api/teams")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN', 'SCHOOL', 'SUPER_ADMIN')")
    public ApiResponse<TeamDetailDto> create(@Valid @RequestBody TeamCreateRequest request,
                                              @AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new BizException(1002, "当前用户不存在，请重新登录"));

        Activity activity = activityRepository.findById(request.activityId()).orElse(null);
        if (activity == null || activity.getApprovalStatus() != ApprovalStatus.PUBLISHED) {
            throw new BizException(400, "活动不存在或未发布");
        }
        if (!registrationRepository.existsByActivityIdAndUserId(activity.getId(), user.getId())) {
            throw new BizException(400, "请先报名该活动，再发布队伍招募");
        }
        if (activity.getStatus() != ActivityStatus.NOT_STARTED && activity.getStatus() != ActivityStatus.ONGOING) {
            throw new BizException(400, "活动已结束，不能发布招募");
        }

        TeamRecruit form = new TeamRecruit();
        form.setActivity(activity);
        form.setTitle(request.title().trim());
        form.setDescription(request.description() == null ? null : request.description().trim());
        form.setNeededCount(request.neededCount());
        form.setContact(request.contact() == null ? null : request.contact().trim());
        TeamRecruit saved = teamService.create(form, user);
        return ApiResponse.ok("招募已发布", teamService.detailOf(saved, user.getId(), true, isStaff(principal)));
    }

    @PostMapping("/api/teams/{id}/leave")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN', 'SCHOOL', 'SUPER_ADMIN')")
    public ApiResponse<Void> leave(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        User user = requireUser(principal);
        teamService.leave(id, user);
        return ApiResponse.ok("已退出队伍", null);
    }

    @DeleteMapping("/api/teams/{id}/mine")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN', 'SCHOOL', 'SUPER_ADMIN')")
    public ApiResponse<Void> deleteMine(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        User user = requireUser(principal);
        teamService.delete(id, user, false);
        return ApiResponse.ok("已删除队伍", null);
    }

    @PostMapping("/api/teams/{id}/join")
    public ApiResponse<TeamJoinResponse> join(@PathVariable Long id,
                                              @AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new BizException(1002, "当前用户不存在，请重新登录"));
        TeamRecruit before = teamService.requireTeam(id);
        Long activityId = before.getActivity().getId();
        boolean wasRegistered = registrationRepository.existsByActivityIdAndUserId(activityId, user.getId());
        TeamRecruit team = teamService.joinAndRegister(id, user);
        long count = registrationRepository.countByActivityId(activityId);
        return ApiResponse.ok("加入成功", new TeamJoinResponse(
                wasRegistered ? "已加入队伍（你此前已报名该活动）" : "已加入队伍，并自动完成活动报名",
                teamService.detailOf(team, user.getId(), true, isStaff(principal)),
                !wasRegistered,
                count));
    }

    private boolean isStaff(UserPrincipal principal) {
        if (principal == null || principal.role() == null) {
            return false;
        }
        return principal.role() == UserRole.ADMIN
                || principal.role() == UserRole.SCHOOL
                || principal.role() == UserRole.SUPER_ADMIN;
    }

    private User requireUser(UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        return userRepository.findById(principal.id())
                .orElseThrow(() -> new BizException(1002, "当前用户不存在，请重新登录"));
    }

    @DeleteMapping("/api/admin/teams/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SCHOOL', 'SUPER_ADMIN')")
    public ApiResponse<Void> adminDelete(@PathVariable Long id,
                                         @AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) {
            throw new BizException(1002, "未登录或登录已过期，请重新登录");
        }
        User actor = userRepository.findById(principal.id())
                .orElseThrow(() -> new BizException(1002, "当前用户不存在，请重新登录"));
        teamService.adminDelete(id, actor);
        return ApiResponse.ok("已解散队伍并通知队员", null);
    }
}

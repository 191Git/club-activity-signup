package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.common.AnonymousNames;
import com.example.clubactivitysignup.dto.team.TeamDetailDto;
import com.example.clubactivitysignup.dto.team.TeamMemberDto;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.PrivateMessage;
import com.example.clubactivitysignup.entity.TeamRecruit;
import com.example.clubactivitysignup.entity.TeamStatus;
import com.example.clubactivitysignup.entity.TeamMember;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.repository.PrivateMessageRepository;
import com.example.clubactivitysignup.repository.RegistrationRepository;
import com.example.clubactivitysignup.repository.TeamMemberRepository;
import com.example.clubactivitysignup.repository.TeamRecruitRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 组队招募业务层：发布招募、加入队伍、退出队伍、关闭招募。
 */
@Service
@Transactional(readOnly = true)
public class TeamService {

    private final TeamRecruitRepository recruitRepository;
    private final TeamMemberRepository memberRepository;
    private final RegistrationRepository registrationRepository;
    private final RegistrationService registrationService;
    private final PrivateMessageRepository privateMessageRepository;
    private final AuditLogService auditLogService;

    public TeamService(TeamRecruitRepository recruitRepository, TeamMemberRepository memberRepository,
                       RegistrationRepository registrationRepository, RegistrationService registrationService,
                       PrivateMessageRepository privateMessageRepository, AuditLogService auditLogService) {
        this.recruitRepository = recruitRepository;
        this.memberRepository = memberRepository;
        this.registrationRepository = registrationRepository;
        this.registrationService = registrationService;
        this.privateMessageRepository = privateMessageRepository;
        this.auditLogService = auditLogService;
    }

    /** 招募列表（分页），自动补全已加入人数。 */
    public Page<TeamRecruit> list(int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), size);
        Page<TeamRecruit> result = recruitRepository.findAllByOrderByCreatedAtDesc(pageable);
        result.getContent().forEach(this::fillMemberCount);
        return result;
    }

    public List<TeamRecruit> findByActivity(Long activityId) {
        List<TeamRecruit> list = recruitRepository.findByActivityIdOrderByCreatedAtDesc(activityId);
        list.forEach(this::fillMemberCount);
        return list;
    }

    public List<TeamRecruit> findByCaptain(Long captainId) {
        List<TeamRecruit> list = recruitRepository.findByCaptainIdOrderByCreatedAtDesc(captainId);
        list.forEach(this::fillMemberCount);
        return list;
    }

    public Optional<TeamRecruit> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        Optional<TeamRecruit> recruit = recruitRepository.findById(id);
        recruit.ifPresent(this::fillMemberCount);
        return recruit;
    }

    public List<TeamMember> members(Long recruitId) {
        return memberRepository.findByRecruitIdOrderByJoinedAtAsc(recruitId);
    }

    public boolean isMember(Long recruitId, Long userId) {
        if (recruitId == null || userId == null) {
            return false;
        }
        return memberRepository.existsByRecruitIdAndUserId(recruitId, userId);
    }

    /** 发布招募：队长自动入队。 */
    @Transactional
    public TeamRecruit create(TeamRecruit form, User captain) {
        form.setId(null);
        form.setCaptain(captain);
        form.setStatus(TeamStatus.OPEN);
        form.setCreatedAt(java.time.LocalDateTime.now());
        TeamRecruit saved = recruitRepository.save(form);
        memberRepository.save(new TeamMember(saved, captain));
        fillMemberCount(saved);
        refreshStatus(saved);
        return saved;
    }

    /** 加入队伍。 */
    @Transactional
    public TeamRecruit join(Long recruitId, User user) {
        TeamRecruit recruit = recruitRepository.findById(recruitId)
                .orElseThrow(() -> new BusinessException("招募信息不存在，可能已被删除"));
        if (memberRepository.existsByRecruitIdAndUserId(recruitId, user.getId())) {
            throw new BusinessException("你已经在这个队伍里了");
        }
        if (recruit.getStatus() != TeamStatus.OPEN) {
            throw new BusinessException("该队伍当前不可加入（" + recruit.getStatus().getLabel() + "）");
        }
        fillMemberCount(recruit);
        if (recruit.isFull()) {
            throw new BusinessException("该队伍已招满");
        }
        memberRepository.save(new TeamMember(recruit, user));
        fillMemberCount(recruit);
        refreshStatus(recruit);
        return recruit;
    }

    /** 退出队伍（队长不能退出，只能删除招募）。 */
    @Transactional
    public TeamRecruit leave(Long recruitId, User user) {
        TeamRecruit recruit = recruitRepository.findById(recruitId)
                .orElseThrow(() -> new BusinessException("招募信息不存在，可能已被删除"));
        if (recruit.getCaptain().getId().equals(user.getId())) {
            throw new BusinessException("队长不能退出，如需解散请删除该招募");
        }
        TeamMember member = memberRepository.findByRecruitIdAndUserId(recruitId, user.getId())
                .orElseThrow(() -> new BusinessException("你还没有加入这个队伍"));
        memberRepository.delete(member);
        fillMemberCount(recruit);
        refreshStatus(recruit);
        return recruit;
    }

    /** 删除招募（队长或管理员）。 */
    @Transactional
    public TeamRecruit delete(Long recruitId, User user, boolean admin) {
        TeamRecruit recruit = recruitRepository.findById(recruitId)
                .orElseThrow(() -> new BusinessException("招募信息不存在，可能已被删除"));
        if (!admin && !recruit.getCaptain().getId().equals(user.getId())) {
            throw new BusinessException("只能删除自己发布的招募");
        }
        memberRepository.findByRecruitIdOrderByJoinedAtAsc(recruitId).forEach(memberRepository::delete);
        recruitRepository.delete(recruit);
        return recruit;
    }

    /** 队长手动关闭招募。 */
    @Transactional
    public TeamRecruit close(Long recruitId, User user, boolean admin) {
        TeamRecruit recruit = recruitRepository.findById(recruitId)
                .orElseThrow(() -> new BusinessException("招募信息不存在，可能已被删除"));
        if (!admin && !recruit.getCaptain().getId().equals(user.getId())) {
            throw new BusinessException("只能关闭自己发布的招募");
        }
        recruit.setStatus(TeamStatus.CLOSED);
        return recruitRepository.save(recruit);
    }

    public long countOpen() {
        return recruitRepository.countByStatus(TeamStatus.OPEN);
    }

    private void fillMemberCount(TeamRecruit recruit) {
        if (recruit != null && recruit.getId() != null) {
            recruit.setMemberCount((int) memberRepository.countByRecruitId(recruit.getId()));
        }
    }

    /** 根据人数自动在「招募中 / 已满员」之间切换。 */
    private void refreshStatus(TeamRecruit recruit) {
        if (recruit.getStatus() == TeamStatus.CLOSED) {
            return;
        }
        TeamStatus status = recruit.isFull() ? TeamStatus.FULL : TeamStatus.OPEN;
        if (recruit.getStatus() != status) {
            recruit.setStatus(status);
            recruitRepository.save(recruit);
        }
    }

    // ---------------- REST 增强：详情 / 联动报名加入 / 管理员删队 ----------------

    public TeamRecruit requireTeam(Long id) {
        return recruitRepository.findById(id)
                .orElseThrow(() -> new BusinessException("招募信息不存在，可能已被删除"));
    }

    /** 队伍详情（脱敏）。withMembers=false 时只返回队伍信息。 */
    public TeamDetailDto detailOf(TeamRecruit recruit, Long currentUserId, boolean withMembers) {
        return detailOf(recruit, currentUserId, withMembers, false);
    }

    /**
     * 队伍详情：viewerIsStaff=true 时成员带真实姓名、学号、手机号；否则保持脱敏（null）。
     */
    public TeamDetailDto detailOf(TeamRecruit recruit, Long currentUserId, boolean withMembers, boolean viewerIsStaff) {
        fillMemberCount(recruit);
        java.util.List<TeamMemberDto> members = java.util.Collections.emptyList();
        if (withMembers) {
            members = memberRepository.findByRecruitIdOrderByJoinedAtAsc(recruit.getId()).stream()
                    .map(member -> new TeamMemberDto(
                            member.getUser().getId(),
                            AnonymousNames.of(member.getUser().getId()),
                            recruit.getCaptain() != null && recruit.getCaptain().getId().equals(member.getUser().getId()),
                            currentUserId != null && currentUserId.equals(member.getUser().getId()),
                            viewerIsStaff ? member.getUser().getRealName() : null,
                            viewerIsStaff ? member.getUser().getStudentNo() : null,
                            viewerIsStaff ? member.getUser().getPhone() : null))
                    .toList();
        }
        Activity activity = recruit.getActivity();
        boolean mine = currentUserId != null && recruit.getCaptain() != null
                && currentUserId.equals(recruit.getCaptain().getId());
        boolean joined = currentUserId != null
                && memberRepository.existsByRecruitIdAndUserId(recruit.getId(), currentUserId);
        return new TeamDetailDto(
                recruit.getId(),
                activity == null ? null : activity.getId(),
                activity == null ? null : activity.getTitle(),
                recruit.getTitle(),
                recruit.getDescription(),
                recruit.getNeededCount(),
                recruit.getMemberCount(),
                recruit.getRemaining(),
                recruit.getStatus().name(),
                recruit.getStatus().getLabel(),
                recruit.getCreatedAtText(),
                members,
                recruit.getContact(),
                mine,
                joined);
    }

    /**
     * 加入队伍并联动报名：同一事务内先确保活动报名存在，再加入队伍；
     * 队伍满员 / 重复加入 / 活动不可报名都会整体回滚。
     */
    @Transactional
    public TeamRecruit joinAndRegister(Long recruitId, User user) {
        TeamRecruit recruit = requireTeam(recruitId);
        if (memberRepository.existsByRecruitIdAndUserId(recruitId, user.getId())) {
            throw new BusinessException("你已经在这个队伍里了");
        }
        if (recruit.getStatus() != TeamStatus.OPEN) {
            throw new BusinessException("该队伍当前不可加入（" + recruit.getStatus().getLabel() + "）");
        }
        fillMemberCount(recruit);
        if (recruit.isFull()) {
            throw new BusinessException("该队伍已招满");
        }
        Long activityId = recruit.getActivity().getId();
        if (!registrationRepository.existsByActivityIdAndUserId(activityId, user.getId())) {
            registrationService.signup(activityId, user.getId(), null);
        }
        memberRepository.save(new TeamMember(recruit, user));
        fillMemberCount(recruit);
        refreshStatus(recruit);
        return recruit;
    }

    /** 管理员解散队伍：通知每位成员重新组队，并写审计日志。 */
    @Transactional
    public void adminDelete(Long recruitId, User actor) {
        TeamRecruit recruit = requireTeam(recruitId);
        java.util.List<TeamMember> members = memberRepository.findByRecruitIdOrderByJoinedAtAsc(recruitId);
        for (TeamMember member : members) {
            User target = member.getUser();
            if (target == null) {
                continue;
            }
            privateMessageRepository.save(new PrivateMessage(
                    actor, target, recruit.getActivity(),
                    "【系统通知】您所在的队伍「" + recruit.getTitle() + "」已被管理员移除，请重新组队。",
                    null));
        }
        members.forEach(memberRepository::delete);
        recruitRepository.delete(recruit);
        auditLogService.record(actor.getId(), actor.getRealName(), "HANDLE_DELETE_TEAM", "TEAM", recruitId,
                recruit.getTitle());
    }

}

package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.entity.TeamRecruit;
import com.example.clubactivitysignup.entity.TeamStatus;
import com.example.clubactivitysignup.entity.TeamMember;
import com.example.clubactivitysignup.entity.User;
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

    public TeamService(TeamRecruitRepository recruitRepository, TeamMemberRepository memberRepository) {
        this.recruitRepository = recruitRepository;
        this.memberRepository = memberRepository;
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
}

package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.common.Permissions;
import com.example.clubactivitysignup.config.LoginInterceptor;
import com.example.clubactivitysignup.entity.Activity;
import com.example.clubactivitysignup.entity.TeamMember;
import com.example.clubactivitysignup.entity.TeamRecruit;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.service.ActivityService;
import com.example.clubactivitysignup.service.BusinessException;
import com.example.clubactivitysignup.service.TeamService;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * 组队招募控制器：多人活动可以发布招人队伍消息，其他同学加入 / 退出。
 * <p>发布招募、加入、退出都是登录用户（含普通用户）即可使用的功能。</p>
 */
@Controller
@RequestMapping("/teams")
@Profile("!spa")
public class TeamController {

    private static final int PAGE_SIZE = 8;

    private final TeamService teamService;
    private final ActivityService activityService;

    public TeamController(TeamService teamService, ActivityService activityService) {
        this.teamService = teamService;
        this.activityService = activityService;
    }

    /** 招募广场：所有进行中的组队消息。 */
    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, Model model, HttpSession session) {
        Page<TeamRecruit> result = teamService.list(page, PAGE_SIZE);
        model.addAttribute("page", result);
        model.addAttribute("recruits", result.getContent());
        model.addAttribute("openTeamCount", teamService.countOpen());

        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (user != null) {
            model.addAttribute("myTeams", teamService.findByCaptain(user.getId()));
        }
        return "teams";
    }

    /** 发布招募页面。 */
    @GetMapping("/new")
    public String createPage(@RequestParam(required = false) Long activityId,
                             Model model, HttpSession session) {
        List<Activity> activities = activityService.searchPublished(null, null, null, 0, 100).getContent()
                .stream().filter(Activity::isAllowTeam).toList();
        model.addAttribute("activities", activities);
        model.addAttribute("selectedActivityId", activityId);
        return "team-edit";
    }

    /** 发布招募。 */
    @PostMapping
    public String create(@RequestParam(required = false) Long activityId,
                         @RequestParam(required = false) String title,
                         @RequestParam(required = false) Integer neededCount,
                         @RequestParam(required = false) String contact,
                         @RequestParam(required = false) String description,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (user == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "发布组队招募需要先登录。");
            return "redirect:/login?redirect=/teams/new";
        }
        if (title == null || title.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", "请填写招募标题。");
            return "redirect:/teams/new";
        }
        if (neededCount == null || neededCount < 2 || neededCount > 50) {
            redirectAttributes.addFlashAttribute("errorMessage", "队伍人数需在 2 ~ 50 人之间。");
            return "redirect:/teams/new";
        }
        Activity activity = activityId == null ? null : activityService.findById(activityId)
                .orElseThrow(() -> new BusinessException("选择的活动不存在"));
        if (activity == null || !activity.isPublished()) {
            redirectAttributes.addFlashAttribute("errorMessage", "请选择一个已发布的活动。");
            return "redirect:/teams/new";
        }
        if (!activity.isAllowTeam()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "「" + activity.getTitle() + "」未开放组队招募，请选择其他支持组队的活动。");
            return "redirect:/teams/new";
        }

        TeamRecruit form = new TeamRecruit();
        form.setActivity(activity);
        form.setTitle(title.trim());
        form.setNeededCount(neededCount);
        form.setContact(contact == null || contact.isBlank() ? null : contact.trim());
        form.setDescription(description == null || description.isBlank() ? null : description.trim());

        TeamRecruit saved = teamService.create(form, user);
        redirectAttributes.addFlashAttribute("successMessage",
                "招募已发布：找 " + (saved.getNeededCount() - 1) + " 位队友，快去邀请同学吧。");
        return "redirect:/teams/" + saved.getId();
    }

    /** 招募详情。 */
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model, HttpSession session) {
        TeamRecruit recruit = teamService.findById(id)
                .orElseThrow(() -> new BusinessException("招募信息不存在，可能已被删除"));
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        List<TeamMember> members = teamService.members(id);

        model.addAttribute("recruit", recruit);
        model.addAttribute("members", members);
        model.addAttribute("joined", user != null && teamService.isMember(id, user.getId()));
        model.addAttribute("isCaptain", user != null && recruit.getCaptain().getId().equals(user.getId()));
        model.addAttribute("canManageTeam", Permissions.canManageTeam(user, recruit));
        return "team-detail";
    }

    /** 加入队伍。 */
    @PostMapping("/{id}/join")
    public String join(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (user == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "加入队伍需要先登录。");
            return "redirect:/login?redirect=/teams/" + id;
        }
        try {
            teamService.join(id, user);
            redirectAttributes.addFlashAttribute("successMessage", "已加入队伍，请联系队长沟通活动细节。");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/teams/" + id;
    }

    /** 退出队伍。 */
    @PostMapping("/{id}/leave")
    public String leave(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (user == null) {
            return "redirect:/login";
        }
        try {
            teamService.leave(id, user);
            redirectAttributes.addFlashAttribute("successMessage", "已退出该队伍。");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/teams/" + id;
    }

    /** 关闭招募（队长或管理员）。 */
    @PostMapping("/{id}/close")
    public String close(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (user == null) {
            return "redirect:/login";
        }
        try {
            teamService.close(id, user, Permissions.isAdmin(user));
            redirectAttributes.addFlashAttribute("successMessage", "招募已关闭，不再接受新的队友。");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/teams/" + id;
    }

    /** 删除招募（队长或管理员）。 */
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (user == null) {
            return "redirect:/login";
        }
        try {
            teamService.delete(id, user, Permissions.isAdmin(user));
            redirectAttributes.addFlashAttribute("successMessage", "招募已删除。");
        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/teams";
    }
}

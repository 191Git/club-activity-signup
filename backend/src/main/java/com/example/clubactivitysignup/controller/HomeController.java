package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.config.LoginInterceptor;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.service.ActivityService;
import com.example.clubactivitysignup.service.RegistrationService;
import com.example.clubactivitysignup.service.StatsService;
import com.example.clubactivitysignup.service.TeamService;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 首页控制器：概览数字、正在报名、即将开始、往期活动与三步引导。
 */
@Controller
@Profile("!spa")
public class HomeController {

    private final ActivityService activityService;
    private final StatsService statsService;
    private final RegistrationService registrationService;
    private final TeamService teamService;

    public HomeController(ActivityService activityService, StatsService statsService,
                          RegistrationService registrationService, TeamService teamService) {
        this.activityService = activityService;
        this.statsService = statsService;
        this.registrationService = registrationService;
        this.teamService = teamService;
    }

    @GetMapping("/")
    public String index(Model model, HttpSession session) {
        var overview = statsService.overview();

        model.addAttribute("hotActivities", activityService.upcoming(4));
        model.addAttribute("ongoingActivities", activityService.ongoingSignups(3));
        model.addAttribute("pastActivities", activityService.pastActivities(3));
        model.addAttribute("activityCount", overview.getActivityCount());
        model.addAttribute("openCount", overview.getOpenActivityCount());
        model.addAttribute("registrationCount", overview.getRegistrationCount());
        model.addAttribute("userCount", overview.getUserCount());
        model.addAttribute("teamCount", teamService.countOpen());

        User currentUser = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (currentUser != null) {
            model.addAttribute("myRegistrationCount", registrationService.countByUser(currentUser.getId()));
        }
        return "index";
    }
}

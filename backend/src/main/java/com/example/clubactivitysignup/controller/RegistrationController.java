package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.config.LoginInterceptor;
import com.example.clubactivitysignup.entity.Registration;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.service.BusinessException;
import com.example.clubactivitysignup.service.RegistrationService;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * 报名控制器：报名、取消报名、我的报名。
 */
@Controller
@Profile("!spa")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    /** 报名。 */
    @PostMapping("/activities/{id}/signup")
    public String signup(@PathVariable Long id,
                         @RequestParam(required = false) String remark,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (user == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "报名前请先登录。");
            return "redirect:/login?redirect=" + "/activities/" + id;
        }
        try {
            registrationService.signup(id, user.getId(), remark);
            redirectAttributes.addFlashAttribute("successMessage", "报名成功，可在「我的报名」中查看。");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/activities/" + id;
    }

    /** 取消报名。 */
    @PostMapping("/registrations/{registrationId}/cancel")
    public String cancel(@PathVariable Long registrationId,
                         @RequestParam(required = false) String from,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (user == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "请先登录。");
            return "redirect:/login";
        }
        String back = "activity".equals(from) ? "redirect:/activities" : "redirect:/my-registrations";
        try {
            Registration removed = registrationService.cancel(registrationId, user.getId(), user.isAdmin());
            redirectAttributes.addFlashAttribute("successMessage",
                    "已取消「" + removed.getActivity().getTitle() + "」的报名。");
            if ("activity".equals(from)) {
                back = "redirect:/activities/" + removed.getActivity().getId();
            }
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return back;
    }

    /** 我的报名。 */
    @GetMapping("/my-registrations")
    public String mine(HttpSession session, Model model) {
        User user = (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        List<Registration> registrations = registrationService.findByUser(user.getId());
        model.addAttribute("registrations", registrations);
        model.addAttribute("count", registrations.size());
        return "my-registrations";
    }
}

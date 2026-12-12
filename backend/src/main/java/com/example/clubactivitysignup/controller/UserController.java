package com.example.clubactivitysignup.controller;

import com.example.clubactivitysignup.config.LoginInterceptor;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.service.BusinessException;
import com.example.clubactivitysignup.service.UserService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/**
 * 登录 / 注册 / 退出控制器。
 */
@Controller
@Profile("!spa")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String redirect, Model model) {
        model.addAttribute("redirect", redirect);
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        @RequestParam(required = false) String redirect,
                        HttpSession session,
                        RedirectAttributes redirectAttributes) {
        Optional<User> user = userService.login(username, password);
        if (user.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "账号或密码不正确，请重试。");
            redirectAttributes.addAttribute("redirect", redirect == null ? "" : redirect);
            return "redirect:/login";
        }
        session.setAttribute(LoginInterceptor.SESSION_USER, user.get());
        redirectAttributes.addFlashAttribute("successMessage", "欢迎回来，" + user.get().getRealName() + "！");

        if (redirect != null && redirect.startsWith("/") && !redirect.startsWith("//")) {
            return "redirect:" + redirect;
        }
        return "redirect:/activities";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("user") User user,
                           BindingResult bindingResult,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "register";
        }
        try {
            User saved = userService.register(user);
            session.setAttribute(LoginInterceptor.SESSION_USER, saved);
            redirectAttributes.addFlashAttribute("successMessage",
                    "注册成功，已自动登录。欢迎加入，" + saved.getRealName() + "！");
            return "redirect:/activities";
        } catch (BusinessException ex) {
            bindingResult.reject("registerError", ex.getMessage());
            return "register";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes redirectAttributes) {
        session.removeAttribute(LoginInterceptor.SESSION_USER);
        redirectAttributes.addFlashAttribute("successMessage", "你已安全退出登录。");
        return "redirect:/";
    }
}

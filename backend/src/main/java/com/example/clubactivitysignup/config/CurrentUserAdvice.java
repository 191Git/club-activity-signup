package com.example.clubactivitysignup.config;

import com.example.clubactivitysignup.common.Permissions;
import com.example.clubactivitysignup.entity.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * 为所有页面注入当前登录用户与权限标记（模板里直接用 ${currentUser} / ${canManage} / ${canApprove}）。
 */
@ControllerAdvice
public class CurrentUserAdvice {

    @ModelAttribute("currentUser")
    public User currentUser(HttpSession session) {
        return (User) session.getAttribute(LoginInterceptor.SESSION_USER);
    }

    /** 是否具备活动管理权限（新建 / 修改 / 删除 / 提交审批 / 发布）。 */
    @ModelAttribute("canManage")
    public boolean canManage(HttpSession session) {
        return Permissions.canManageActivity(currentUser(session));
    }

    /** 是否具备学校审批权限。 */
    @ModelAttribute("canApprove")
    public boolean canApprove(HttpSession session) {
        return Permissions.canApproveActivity(currentUser(session));
    }

    /** 是否可查看数据看板（平台管理人员）。 */
    @ModelAttribute("canViewStats")
    public boolean canViewStats(HttpSession session) {
        return Permissions.canViewStats(currentUser(session));
    }

    /** 是否已登录。 */
    @ModelAttribute("loggedIn")
    public boolean loggedIn(HttpSession session) {
        return currentUser(session) != null;
    }
}

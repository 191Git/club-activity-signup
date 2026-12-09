package com.example.clubactivitysignup.config;

import com.example.clubactivitysignup.common.Permissions;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.service.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

/**
 * 统一异常处理：把异常转换成友好的错误页面，而不是白页堆栈。
 * <p>用 ModelAndView 直接设置状态码，不调用 sendError，避免再次触发 /error 造成循环处理。</p>
 * <p>注意：异常处理方法不会执行 {@code @ModelAttribute}，所以这里手动补齐页头需要的登录/权限变量。</p>
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 业务异常：如活动不存在、未发布、驳回原因缺失等可预期错误。 */
    @ExceptionHandler(BusinessException.class)
    public ModelAndView handleBusiness(BusinessException ex, HttpServletRequest request, HttpSession session) {
        log.warn("业务异常：{} ({})", ex.getMessage(), request.getRequestURI());
        return errorPage(HttpStatus.BAD_REQUEST, ex.getMessage(), request, session);
    }

    /** 其他异常：记录日志并给出错误页，不暴露堆栈细节。 */
    @ExceptionHandler(Exception.class)
    public ModelAndView handleOther(Exception ex, HttpServletRequest request, HttpSession session) {
        log.error("系统异常：{}", request.getRequestURI(), ex);
        String message = ex.getMessage() == null ? "服务器内部错误，请稍后重试" : ex.getMessage();
        return errorPage(HttpStatus.INTERNAL_SERVER_ERROR, message, request, session);
    }

    private ModelAndView errorPage(HttpStatus status, String message,
                                   HttpServletRequest request, HttpSession session) {
        ModelAndView mv = new ModelAndView("error", status);
        mv.addObject("status", status.value());
        mv.addObject("message", message);
        mv.addObject("path", request.getRequestURI());

        // 手动补齐页头模板依赖的模型属性（异常处理不会走 @ModelAttribute）
        User currentUser = session == null ? null
                : (User) session.getAttribute(LoginInterceptor.SESSION_USER);
        mv.addObject("currentUser", currentUser);
        mv.addObject("loggedIn", currentUser != null);
        mv.addObject("canManage", Permissions.canManageActivity(currentUser));
        mv.addObject("canApprove", Permissions.canApproveActivity(currentUser));
        return mv;
    }
}

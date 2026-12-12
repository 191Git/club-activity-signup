package com.example.clubactivitysignup.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置：注册登录拦截器与需要登录才能访问的页面。
 */
@Configuration
@Profile("!spa")
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns(
                        "/activities/new",
                        "/activities/*/edit",
                        "/manage/**",
                        "/approvals/**",
                        "/my-registrations",
                        "/stats",
                        "/teams/new");
    }
}

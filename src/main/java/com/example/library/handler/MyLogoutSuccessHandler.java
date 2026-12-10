package com.example.library.handler;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.stereotype.Component;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
public class MyLogoutSuccessHandler implements LogoutSuccessHandler {

    @org.springframework.beans.factory.annotation.Autowired
    private com.example.library.service.SystemLogService systemLogService;

    @Override
    public void onLogoutSuccess(HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException {

        if (authentication != null && authentication.getName() != null) {
            systemLogService.log("LOGIN_LOGOUT", "登出成功", "User: " + authentication.getName(), authentication.getName());
        }

        response.sendRedirect("/login?logout");
    }
}

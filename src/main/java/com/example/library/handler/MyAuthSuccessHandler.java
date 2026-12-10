// 建立自訂成功處理器：顯示"登入成功"
package com.example.library.handler;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.GrantedAuthority;
import java.util.Collection;

@Component
public class MyAuthSuccessHandler implements AuthenticationSuccessHandler {

    @org.springframework.beans.factory.annotation.Autowired
    private com.example.library.service.SystemLogService systemLogService;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException {
        // Log login success
        systemLogService.log("LOGIN_LOGOUT", "登入成功", "User: " + authentication.getName(), authentication.getName());

        // 根據角色導向不同頁面
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();

        boolean isAdmin = authorities.stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isUser = authorities.stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_USER"));

        if (isAdmin) {
            response.sendRedirect("/admin?loginSuccess=true");
        } else if (isUser) {
            response.sendRedirect("/?loginSuccess=true");
        } else {
            response.sendRedirect("/login?error"); // 沒有角色就回登入
        }

        // 導向首頁，並帶上登入成功的參數
        // response.sendRedirect("/?loginSuccess=true");
    }
}

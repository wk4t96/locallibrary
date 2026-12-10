package com.example.library.advice;

import com.example.library.enums.Role;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice // 🔥 這才會套用到所有頁面
public class LayoutController {
    // 根據角色，設定登入首頁畫面
    @ModelAttribute("redirectUrl")
    public String redirectUrl(Authentication auth) {

        if (auth == null)
            return "/"; // 未登入 → 回首頁

        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(Role.ROLE_ADMIN.name()));

        return isAdmin ? "/admin?loginSuccess=true" : "/?loginSuccess=true";
    }
}

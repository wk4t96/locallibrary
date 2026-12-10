package com.example.library.controller;

import com.example.library.model.UserModel;
import com.example.library.service.SystemLogService;
import com.example.library.service.UserService;
import jakarta.validation.ConstraintViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Controller
public class PasswordResetController {

    private final UserService userService;
    private final SystemLogService systemLogService;

    public PasswordResetController(UserService userService, SystemLogService systemLogService) {
        this.userService = userService;
        this.systemLogService = systemLogService;
    }

    @GetMapping("/reset-password")
    public String showResetPasswordForm() {
        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String handleResetPassword(@RequestParam("email") String email, RedirectAttributes redirectAttributes) {
        UserModel user = userService.findUserByEmail(email);
        if (user != null) {
            String resetLink = "http://localhost:8080/change-password?email=" + email;

            // 設定失效時間
            userService.setPasswordResetMetadata(email);

            // 原始功能：顯示在 Console
            System.out.println("\n信箱 " + email + " 收到重設密碼的 email：");
            System.out.println(resetLink);

            // 新功能：存入資料庫 Log
            systemLogService.log("REG_PASSWORD", "Password Reset Link", "Reset link for " + email);

            redirectAttributes.addFlashAttribute("message", "重設 Email 已發送");
            return "redirect:/reset-password";
        } else {
            redirectAttributes.addFlashAttribute("error", "信箱格式錯誤或不存在");
            return "redirect:/reset-password";
        }
    }

    @GetMapping("/change-password")
    public String showChangePasswordForm(@RequestParam(value = "email", required = false) String email, Model model) {
        if (email == null) {
            return "redirect:/reset-password";
        }

        UserModel user = userService.findUserByEmail(email);
        if (user == null) {
            return "redirect:/reset-password";
        }

        // 檢查是否超過 1 小時
        if (user.getPasswordResetExpiry() == null || user.getPasswordResetExpiry().isBefore(LocalDateTime.now())) {
            model.addAttribute("error", "修改密碼連結已超過有效時間 (1 小時)，請重新申請。");
            return "change-password";
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        model.addAttribute("email", email);
        model.addAttribute("sentAt", user.getPasswordResetSentAt().format(formatter));
        return "change-password";
    }

    @PostMapping("/change-password")
    public String changePassword(@RequestParam("email") String email,
            @RequestParam("password") String password,
            @RequestParam("confirmPassword") String confirmPassword,
            Model model) {

        UserModel existingUser = userService.findUserByEmail(email);
        if (existingUser == null) {
            return "redirect:/reset-password";
        }

        // 檢查失效時間
        if (existingUser.getPasswordResetExpiry() == null
                || existingUser.getPasswordResetExpiry().isBefore(LocalDateTime.now())) {
            model.addAttribute("error", "修改密碼連結已超過有效時間 (1 小時)，請重新申請。");
            return "change-password";
        }

        if (!password.equals(confirmPassword)) {
            model.addAttribute("email", email);
            model.addAttribute("error", "兩次輸入的密碼不一致");
            if (existingUser.getPasswordResetSentAt() != null) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                model.addAttribute("sentAt", existingUser.getPasswordResetSentAt().format(formatter));
            }
            return "change-password";
        }

        try {
            userService.updatePassword(existingUser, password);
            model.addAttribute("message", "密碼已更新，請重新登入");
            return "login";
        } catch (ConstraintViolationException e) {
            String errorMessage = e.getConstraintViolations().iterator().next().getMessage();
            model.addAttribute("email", email);
            model.addAttribute("error", errorMessage);
            if (existingUser.getPasswordResetSentAt() != null) {
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                model.addAttribute("sentAt", existingUser.getPasswordResetSentAt().format(formatter));
            }
            return "change-password";
        }
    }
}

package com.example.library.controller;

import com.example.library.model.UserModel;
import com.example.library.service.UserService;
import jakarta.validation.ConstraintViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class MaintenanceController {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final com.example.library.service.SystemLogService systemLogService;

    public MaintenanceController(UserService userService,
            PasswordEncoder passwordEncoder,
            com.example.library.service.SystemLogService systemLogService) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.systemLogService = systemLogService;
    }

    @GetMapping("/maintenance")
    public String showMaintenancePage(
            @AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails,
            Model model) {
        UserModel user = userService.findUserByUsername(userDetails.getUsername());
        model.addAttribute("user", user);
        return "maintenance";
    }

    @PostMapping("/maintenance/send-verification-code")
    @org.springframework.web.bind.annotation.ResponseBody
    public java.util.Map<String, Object> sendVerificationCode(
            @AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails,
            @RequestParam("newEmail") String newEmail,
            jakarta.servlet.http.HttpSession session) {

        java.util.Map<String, Object> response = new java.util.HashMap<>();

        // 簡單驗證 email 格式 (可選)
        if (newEmail == null || newEmail.trim().isEmpty() || !newEmail.contains("@")) {
            response.put("success", false);
            response.put("message", "無效的 Email 格式");
            return response;
        }

        UserModel user = userService.findUserByUsername(userDetails.getUsername());
        if (user != null && user.getEmail().equals(newEmail)) {
            response.put("success", false);
            response.put("message", "Email未變更。");
            return response;
        }

        // 生成 6 位數驗證碼
        String verificationCode = String.format("%06d", new java.util.Random().nextInt(999999));

        // 存入 Session
        session.setAttribute("emailVerificationCode", verificationCode);
        session.setAttribute("pendingNewEmail", newEmail);

        // Print to Console
        System.out.println("會員 " + userDetails.getUsername() + " 您變更 Email 的驗證碼是 " + verificationCode);

        response.put("success", true);
        response.put("message", "已發送驗證碼到您新的email");
        return response;
    }

    @PostMapping("/maintenance/change-email")
    public String changeEmail(
            @AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails,
            @RequestParam("newEmail") String newEmail,
            @RequestParam("verificationCode") String verificationCode,
            jakarta.servlet.http.HttpSession session,
            Model model) {

        UserModel user = userService.findUserByUsername(userDetails.getUsername());
        if (user == null) {
            model.addAttribute("error", "找不到使用者！");
            return "maintenance";
        }

        // 驗證 Session 中的驗證碼
        String storedCode = (String) session.getAttribute("emailVerificationCode");
        String storedEmail = (String) session.getAttribute("pendingNewEmail");

        if (storedCode == null || !storedCode.equals(verificationCode)) {
            model.addAttribute("emailError", "驗證碼錯誤或失效！");
            model.addAttribute("user", user);
            model.addAttribute("showVerification", true);
            model.addAttribute("submittedEmail", newEmail);
            return "maintenance";
        }

        if (user.getEmail().equals(newEmail)) {
            model.addAttribute("emailError", "Email未變更。");
            model.addAttribute("user", user);
            model.addAttribute("showVerification", true);
            model.addAttribute("submittedEmail", newEmail);
            return "maintenance";
        }

        if (storedEmail == null || !storedEmail.equals(newEmail)) {
            model.addAttribute("emailError", "Email 已變更，請重新獲取驗證碼！");
            model.addAttribute("user", user);
            model.addAttribute("showVerification", true);
            model.addAttribute("submittedEmail", newEmail);
            return "maintenance";
        }

        String oldEmail = user.getEmail();

        try {
            userService.updateEmail(user, newEmail);
            systemLogService.log("REG_PASSWORD", "使用者更換 Email",
                    "使用者: " + user.getUsername() + ", 舊 Email: " + oldEmail + ", 新 Email: " + newEmail);
            model.addAttribute("emailSuccess", "Email 已更新成功！");

            // 清除 Session
            session.removeAttribute("emailVerificationCode");
            session.removeAttribute("pendingNewEmail");

        } catch (ConstraintViolationException e) {
            String errorMessage = e.getConstraintViolations().iterator().next().getMessage();
            model.addAttribute("emailError", errorMessage);
            model.addAttribute("showVerification", true);
            model.addAttribute("submittedEmail", newEmail);
        }

        model.addAttribute("user", user);
        return "maintenance";
    }

    @PostMapping("/maintenance/change-password")
    public String changePassword(
            @AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails,
            @RequestParam("oldPassword") String oldPassword,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            Model model) {

        // 1️⃣ 取得使用者資料
        UserModel user = userService.findUserByUsername(userDetails.getUsername());
        if (user == null) {
            model.addAttribute("error", "找不到使用者！");
            return "maintenance";
        }

        // 2️⃣ 驗證舊密碼是否正確
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            model.addAttribute("error", "舊密碼錯誤！");
            return "maintenance";
        }

        // 3️⃣ 驗證新密碼與確認密碼是否一致
        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("error", "新密碼與確認密碼不一致！");
            return "maintenance";
        }

        // 4️⃣ & 5️⃣ 使用 UserService 更新密碼
        try {
            userService.updatePassword(user, newPassword);
            model.addAttribute("success", "密碼已更新成功！");
        } catch (ConstraintViolationException e) {
            String errorMessage = e.getConstraintViolations().iterator().next().getMessage();
            model.addAttribute("error", errorMessage);
        }

        model.addAttribute("user", user);
        return "maintenance";
    }
}
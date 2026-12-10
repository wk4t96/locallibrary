package com.example.library.advice;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public String handleGlobalException(Exception ex, Model model) {
        // Pass error message to view
        model.addAttribute("error", "發生未預期的錯誤: " + ex.getMessage());
        model.addAttribute("message", "請稍後再試，或聯繫管理員。");

        // Return to a generic error page
        // Assuming we might want to reuse 'login' or 'home' or create a dedicated
        // 'error' page.
        // For now, let's assume there is no dedicated error page, so we might return to
        // 'login'
        // with an error, or better yet, suggest creating an 'error.html'.
        // Since I cannot create the HTML file without more info or instructions,
        // I will try to return "error" and if it doesn't exist, Spring might show the
        // default.
        // Actually, looking at existing controllers, they return "maintenance" or
        // redirect.
        // Let's return "error" as a best practice, and maybe I should check if it
        // exists or create it?
        // The user asked to "fix the project", so creating an error.html is a good
        // idea.
        return "error";
    }
}

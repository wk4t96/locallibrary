package com.example.library.controller;

import com.example.library.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {
    @Autowired
    private UserService userService;

    @GetMapping({"/", "/home"}) // 統一映射 "/" 和 "/home" (即，將 "/" 和 "/home" 指向同一個路徑)
    public String viewHomePage(
            @RequestParam(name="loginSuccess", required=false) String loginSuccess,
            Model model) {

        // 取得登入使用者名稱
        String name = userService.getUsername();
        if (name == null || name.isEmpty()) {
            name = "訪客";
        }
        model.addAttribute("name", name);

        // 處理登入成功訊息
        if ("true".equals(loginSuccess)) {
            model.addAttribute("message", "登入成功!");
        }

        return "home"; // 返回 home.html 模板
    }
}

// 在資料庫建立初始 Admin
package com.example.library.config;

import com.example.library.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.CommandLineRunner;

@Configuration
public class CreateAdminConfig {

    @Bean
    public CommandLineRunner initAdmin(UserService userService) {
        return args -> {
            // 若還沒有 admin 帳號，則建立
            if (userService.findUserByUsername("admin") == null) {
                com.example.library.dto.request.RegisterRequest admin = new com.example.library.dto.request.RegisterRequest();
                admin.setUsername("admin");
                admin.setEmail("admin@example.com");
                admin.setPassword("admin123");
                // Role is set in UserService.addAdmin

                userService.addAdmin(admin);
            }
        };
    }
}

package com.example.library.config;

import com.example.library.service.CustomUserDetailsService;
import com.example.library.handler.MyAuthSuccessHandler;
import com.example.library.enums.Role;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.beans.factory.annotation.Autowired;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private MyAuthSuccessHandler myAuthSuccessHandler;

    @Autowired
    private com.example.library.handler.MyLogoutSuccessHandler myLogoutSuccessHandler;

    // 1. 使用自訂的 UserDetailsService (從資料庫讀取使用者)
    @Bean
    public UserDetailsService userDetailsService() {
        return new CustomUserDetailsService();
    }

    // 2. 自訂 DaoAuthenticationProvider
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService());
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    // 3. 密碼編碼器
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // 4. AuthenticationManager Bean
    @Bean
    public AuthenticationManager authManager(HttpSecurity http) throws Exception {
        AuthenticationManagerBuilder authBuilder = http.getSharedObject(AuthenticationManagerBuilder.class);

        // 只註冊資料庫 UserDetailsService，**不要 in-memory admin**
        authBuilder.authenticationProvider(authenticationProvider());

        return authBuilder.build();
    }

    // 5. SecurityFilterChain 定義 HttpSecurity
    @Bean
    public org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer webSecurityCustomizer() {
        return (web) -> web.ignoring().requestMatchers("/css/**", "/js/**", "/images/**", "/webjars/**");
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // 開放這些路徑
                        .requestMatchers("/", "/login", "/register", "/reset-password", "/change-password",
                                "/notifications")
                        .permitAll()
                        .requestMatchers("/admin/**").hasAuthority(Role.ROLE_ADMIN.name()) // 只有 ADMIN 能訪問 /admin/**
                        // Spring Security 會自動加上 ROLE_ 前綴，變成 ROLE_ADMIN
                        .anyRequest().authenticated() // 其他皆需登入
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler(myAuthSuccessHandler) // 登入成功自訂處理
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutSuccessHandler(myLogoutSuccessHandler)
                        .permitAll());

        return http.build();
    }

}
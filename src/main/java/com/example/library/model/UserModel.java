package com.example.library.model;

import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// 建立、定義 user 資料表，預期欄位有 id、username、email、password、role
// @Getter & @Setter：自動產生對應的 getter 和 setter
@Entity
@Table(name = "app_user")
@Getter
@Setter
public class UserModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Changed to Long as per schema

    @Column(unique = true, nullable = false)
    private String username;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String role = "ROLE_USER"; // 預設為一般使用者

    @Column
    private LocalDateTime passwordResetExpiry;

    @Column
    private LocalDateTime passwordResetSentAt;

}
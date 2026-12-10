package com.example.library.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "system_log")
@Getter
@Setter
public class SystemLogModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String operation;

    @Column(columnDefinition = "TEXT")
    private String details;

    @Column(name = "admin_username")
    private String adminUsername;

    @Column(name = "log_type")
    private String logType;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public SystemLogModel() {
    }

    public SystemLogModel(String logType, String operation, String details, String adminUsername) {
        this.logType = logType;
        this.operation = operation;
        this.details = details;
        this.adminUsername = adminUsername;
        this.createdAt = LocalDateTime.now();
    }
}

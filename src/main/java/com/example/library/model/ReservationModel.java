package com.example.library.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "reservation")
@Getter
@Setter
public class ReservationModel {

    @Id
    private String id; // UUID string

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "instance_id", nullable = false, unique = true)
    private BookInstanceModel bookInstance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "borrower_id", nullable = false)
    private UserModel borrower;

    @Column(name = "reserve_date", nullable = false)
    private LocalDate reserveDate;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

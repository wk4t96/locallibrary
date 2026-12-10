package com.example.library.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Entity
@Table(name = "book_instance")
@Getter
@Setter
public class BookInstanceModel {

    @Id
    private String id; // UUID string

    @Column(nullable = false)
    private String imprint;

    @Column(name = "due_back")
    private LocalDate dueBack;

    @Column(length = 1)
    private String status; // 'd': Maintenance, 'o': On loan, etc.

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id")
    private BookModel book;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "borrower_id")
    private UserModel borrower;

    @OneToOne(mappedBy = "bookInstance", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private ReservationModel reservation;
}

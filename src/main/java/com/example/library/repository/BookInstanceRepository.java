package com.example.library.repository;

import com.example.library.model.BookInstanceModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface BookInstanceRepository
                extends JpaRepository<BookInstanceModel, String>, JpaSpecificationExecutor<BookInstanceModel> {
        java.util.List<BookInstanceModel> findByBookId(Long bookId);

        java.util.List<BookInstanceModel> findByBorrower(com.example.library.model.UserModel borrower);

        java.util.List<BookInstanceModel> findByStatus(String status);

        @org.springframework.data.jpa.repository.Query("SELECT b FROM BookInstanceModel b LEFT JOIN b.reservation r " +
                        "WHERE (b.dueBack <= :endDate AND (b.status = 'o' OR b.status = 'd')) " +
                        "OR (r.reserveDate <= :endDate)")
        org.springframework.data.domain.Page<BookInstanceModel> findExpiringWithinRange(
                        @org.springframework.data.repository.query.Param("endDate") java.time.LocalDate endDate,
                        org.springframework.data.domain.Pageable pageable);

        @org.springframework.data.jpa.repository.Query("SELECT b FROM BookInstanceModel b LEFT JOIN b.reservation r " +
                        "WHERE ((b.borrower = :user AND b.dueBack <= :endDate AND (b.status = 'o' OR b.status = 'd'))) "
                        +
                        "OR (r.borrower = :user AND r.reserveDate <= :endDate)")
        java.util.List<BookInstanceModel> findExpiringWithinRangeByUser(
                        @org.springframework.data.repository.query.Param("user") com.example.library.model.UserModel user,
                        @org.springframework.data.repository.query.Param("endDate") java.time.LocalDate endDate);

        org.springframework.data.domain.Page<BookInstanceModel> findByBookTitleContainingIgnoreCase(String title,
                        org.springframework.data.domain.Pageable pageable);

        @org.springframework.data.jpa.repository.Query("SELECT b FROM BookInstanceModel b LEFT JOIN b.reservation r " +
                        "WHERE b.borrower = :user OR r.borrower = :user")
        java.util.List<BookInstanceModel> findBorrowedOrReservedByUser(
                        @org.springframework.data.repository.query.Param("user") com.example.library.model.UserModel user);

        @org.springframework.data.jpa.repository.Query("SELECT b FROM BookInstanceModel b LEFT JOIN b.reservation r " +
                        "WHERE b.borrower = :user OR r.borrower = :user")
        org.springframework.data.domain.Page<BookInstanceModel> findBorrowedOrReservedByUser(
                        @org.springframework.data.repository.query.Param("user") com.example.library.model.UserModel user,
                        org.springframework.data.domain.Pageable pageable);

        @org.springframework.data.jpa.repository.Query("SELECT b FROM BookInstanceModel b LEFT JOIN b.reservation r " +
                        "WHERE (b.borrower = :user OR r.borrower = :user) AND LOWER(b.book.title) LIKE LOWER(CONCAT('%', :search, '%'))")
        org.springframework.data.domain.Page<BookInstanceModel> findBorrowedOrReservedByUserAndTitle(
                        @org.springframework.data.repository.query.Param("user") com.example.library.model.UserModel user,
                        @org.springframework.data.repository.query.Param("search") String search,
                        org.springframework.data.domain.Pageable pageable);

        // New methods for splitting borrowed and reserved
        org.springframework.data.domain.Page<BookInstanceModel> findByBorrower(
                        com.example.library.model.UserModel borrower,
                        org.springframework.data.domain.Pageable pageable);

        @org.springframework.data.jpa.repository.Query("SELECT b FROM BookInstanceModel b WHERE b.borrower = :user AND LOWER(b.book.title) LIKE LOWER(CONCAT('%', :search, '%'))")
        org.springframework.data.domain.Page<BookInstanceModel> findByBorrowerAndTitle(
                        @org.springframework.data.repository.query.Param("user") com.example.library.model.UserModel user,
                        @org.springframework.data.repository.query.Param("search") String search,
                        org.springframework.data.domain.Pageable pageable);

        @org.springframework.data.jpa.repository.Query("SELECT b FROM BookInstanceModel b WHERE b.reservation.borrower = :user")
        org.springframework.data.domain.Page<BookInstanceModel> findReservedByUser(
                        @org.springframework.data.repository.query.Param("user") com.example.library.model.UserModel user,
                        org.springframework.data.domain.Pageable pageable);

        @org.springframework.data.jpa.repository.Query("SELECT b FROM BookInstanceModel b WHERE b.reservation.borrower = :user AND LOWER(b.book.title) LIKE LOWER(CONCAT('%', :search, '%'))")
        org.springframework.data.domain.Page<BookInstanceModel> findReservedByUserAndTitle(
                        @org.springframework.data.repository.query.Param("user") com.example.library.model.UserModel user,
                        @org.springframework.data.repository.query.Param("search") String search,
                        org.springframework.data.domain.Pageable pageable);

        @org.springframework.transaction.annotation.Transactional
        @org.springframework.data.jpa.repository.Modifying
        @org.springframework.data.jpa.repository.Query("UPDATE BookInstanceModel b SET b.borrower = NULL WHERE b.borrower.id = :userId")
        void nullifyBorrower(@org.springframework.data.repository.query.Param("userId") Long userId);

        @org.springframework.transaction.annotation.Transactional
        @org.springframework.data.jpa.repository.Modifying
        @org.springframework.data.jpa.repository.Query(value = "UPDATE book_instance SET borrower_id = borrower_id - 1 WHERE borrower_id > :deletedId", nativeQuery = true)
        void decrementBorrowerId(@org.springframework.data.repository.query.Param("deletedId") Long deletedId);
}

package com.example.library.repository;

import com.example.library.model.ReservationModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<ReservationModel, String> {
    Optional<ReservationModel> findByBookInstanceId(String instanceId);

    java.util.List<ReservationModel> findByBorrower(com.example.library.model.UserModel borrower);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM ReservationModel r WHERE r.borrower.id = :userId")
    void deleteByBorrowerId(@org.springframework.data.repository.query.Param("userId") Long userId);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(value = "UPDATE reservation SET borrower_id = borrower_id - 1 WHERE borrower_id > :deletedId", nativeQuery = true)
    void decrementBorrowerId(@org.springframework.data.repository.query.Param("deletedId") Long deletedId);
}

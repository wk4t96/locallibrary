package com.example.library.repository;

import com.example.library.model.UserModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// 派生查詢方法：Spring Data 會在執行時根據方法名稱自動產生實作，
// 對應到 UserModel 的 email 欄位並執行查詢。
@Repository
public interface UserRepository extends JpaRepository<UserModel, Long> {
    UserModel findByEmail(String email);

    UserModel findByUsername(String username);
    // boolean existsByEmail(String email);
    // boolean existsByUsername(String username);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(value = "UPDATE app_user SET id = id - 1 WHERE id > :deletedId", nativeQuery = true)
    void decrementId(@org.springframework.data.repository.query.Param("deletedId") Long deletedId);

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(value = "ALTER TABLE app_user AUTO_INCREMENT = 1", nativeQuery = true)
    void resetAutoIncrement();

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(value = "SET FOREIGN_KEY_CHECKS = 0", nativeQuery = true)
    void disableForeignKeyChecks();

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query(value = "SET FOREIGN_KEY_CHECKS = 1", nativeQuery = true)
    void enableForeignKeyChecks();
}
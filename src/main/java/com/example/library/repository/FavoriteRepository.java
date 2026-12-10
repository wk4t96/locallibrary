package com.example.library.repository;

import com.example.library.model.FavoriteModel;
import com.example.library.model.UserModel;
import com.example.library.model.BookModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FavoriteRepository extends JpaRepository<FavoriteModel, Long> {
    List<FavoriteModel> findByUser(UserModel user);

    Page<FavoriteModel> findByUser(UserModel user, Pageable pageable);

    Optional<FavoriteModel> findByUserAndBook(UserModel user, BookModel book);

    boolean existsByUserAndBook(UserModel user, BookModel book);

    void deleteByUserAndBook(UserModel user, BookModel book);
}

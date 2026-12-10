package com.example.library.service;

import com.example.library.model.BookModel;
import com.example.library.model.FavoriteModel;
import com.example.library.model.UserModel;
import com.example.library.repository.BookRepository;
import com.example.library.repository.FavoriteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class FavoriteService {

    @Autowired
    private FavoriteRepository favoriteRepository;

    @Autowired
    private BookRepository bookRepository;

    @Transactional(readOnly = true)
    public Page<FavoriteModel> getUserFavorites(UserModel user, Pageable pageable) {
        return favoriteRepository.findByUser(user, pageable);
    }

    @Transactional(readOnly = true)
    public List<FavoriteModel> getUserFavoritesList(UserModel user) {
        return favoriteRepository.findByUser(user);
    }

    @Transactional
    public boolean toggleFavorite(UserModel user, Long bookId) {
        BookModel book = bookRepository.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found"));

        Optional<FavoriteModel> existing = favoriteRepository.findByUserAndBook(user, book);
        if (existing.isPresent()) {
            favoriteRepository.delete(existing.get());
            return false; // Removed
        } else {
            FavoriteModel favorite = new FavoriteModel(user, book);
            favoriteRepository.save(favorite);
            return true; // Added
        }
    }

    @Transactional(readOnly = true)
    public boolean isFavorite(UserModel user, Long bookId) {
        BookModel book = bookRepository.findById(bookId).orElse(null);
        if (book == null)
            return false;
        return favoriteRepository.existsByUserAndBook(user, book);
    }
}

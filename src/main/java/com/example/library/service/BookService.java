package com.example.library.service;

import com.example.library.model.BookModel;
import com.example.library.repository.BookRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BookService {

    @Autowired
    private BookRepository bookRepository;

    public List<BookModel> findAll() {
        return bookRepository.findAll();
    }

    public org.springframework.data.domain.Page<BookModel> findAll(org.springframework.data.domain.Pageable pageable) {
        return bookRepository.findAll(pageable);
    }

    public BookModel save(BookModel book) {
        return bookRepository.save(book);
    }

    public void deleteById(Long id) {
        if (id != null) {
            bookRepository.deleteById(id);
        }
    }

    public java.util.Optional<BookModel> findById(Long id) {
        return bookRepository.findById(id);
    }

    public org.springframework.data.domain.Page<BookModel> findByAuthorId(Long authorId,
            org.springframework.data.domain.Pageable pageable) {
        return bookRepository.findByAuthorId(authorId, pageable);
    }

    public org.springframework.data.domain.Page<BookModel> findByGenreId(Long genreId,
            org.springframework.data.domain.Pageable pageable) {
        return bookRepository.findByGenres_Id(genreId, pageable);
    }

    public org.springframework.data.domain.Page<BookModel> findByLanguageId(Long languageId,
            org.springframework.data.domain.Pageable pageable) {
        return bookRepository.findByLanguageId(languageId, pageable);
    }
}

package com.example.library.repository;

import com.example.library.model.BookModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BookRepository extends JpaRepository<BookModel, Long> {
        org.springframework.data.domain.Page<BookModel> findByAuthorId(Long authorId,
                        org.springframework.data.domain.Pageable pageable);

        org.springframework.data.domain.Page<BookModel> findByGenres_Id(Long genreId,
                        org.springframework.data.domain.Pageable pageable);

        org.springframework.data.domain.Page<BookModel> findByLanguageId(Long languageId,
                        org.springframework.data.domain.Pageable pageable);
}

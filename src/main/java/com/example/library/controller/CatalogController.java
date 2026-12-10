package com.example.library.controller;

import com.example.library.model.BookModel;
import com.example.library.model.AuthorModel;
import com.example.library.service.BookService;
import com.example.library.repository.BookInstanceRepository;
import com.example.library.repository.AuthorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class CatalogController {

    @Autowired
    private BookService bookService;

    @Autowired
    private BookInstanceRepository bookInstanceRepository;

    @Autowired
    private AuthorRepository authorRepository;

    @GetMapping("/catalog/book/{id}")
    public String bookDetail(@PathVariable Long id, Model model) {
        java.util.Optional<BookModel> book = bookService.findById(id);
        if (book.isPresent()) {
            model.addAttribute("book", book.get());
            model.addAttribute("bookInstances", bookInstanceRepository.findByBookId(id));
            return "book_detail";
        } else {
            return "redirect:/admin/catalog"; // or simple error page
        }
    }

    @GetMapping("/catalog/author/{id}")
    public String authorDetail(@PathVariable Long id, Model model) {
        java.util.Optional<AuthorModel> author = authorRepository.findById(id);
        if (author.isPresent()) {
            model.addAttribute("author", author.get());
            model.addAttribute("books",
                    bookService.findByAuthorId(id, org.springframework.data.domain.PageRequest.of(0, 100)));
            return "author_detail";
        } else {
            return "redirect:/admin/catalog";
        }
    }
}

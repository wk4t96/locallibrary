package com.example.library.controller;

import com.example.library.model.BookInstanceModel;
import com.example.library.service.BookInstanceService;
import com.example.library.service.BookInstanceSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.ui.Model;
import org.springframework.web.util.UriComponentsBuilder;

final class ControllerRedirectHelper {

    private static final int COPIES_PAGE_SIZE = 10;

    private ControllerRedirectHelper() {
    }

    /**
     * Loads the sorted, filtered page of BookInstanceModel and populates shared copies view attributes.
     */
    static void populateCopiesModel(
            Model model,
            BookInstanceService bookInstanceService,
            String search,
            int page,
            String sortField,
            String sortDir) {
        int safePage = Math.max(page, 0);
        String normalizedSortField = BookInstanceSpecification.normalizeSortField(sortField);
        String normalizedSortDir = normalizedSortField != null
                ? (BookInstanceSpecification.normalizeSortDir(sortDir) != null
                        ? BookInstanceSpecification.normalizeSortDir(sortDir)
                        : "asc")
                : null;

        Page<BookInstanceModel> instancePage = bookInstanceService.getBookInstances(
                search, normalizedSortField, normalizedSortDir, PageRequest.of(safePage, COPIES_PAGE_SIZE));
        if (safePage > 0 && instancePage.isEmpty() && instancePage.getTotalPages() > 0) {
            safePage = instancePage.getTotalPages() - 1;
            instancePage = bookInstanceService.getBookInstances(
                    search, normalizedSortField, normalizedSortDir, PageRequest.of(safePage, COPIES_PAGE_SIZE));
        }

        if (search != null && !search.trim().isEmpty()) {
            model.addAttribute("search", search.trim());
        }
        model.addAttribute("currentPage", safePage);
        model.addAttribute("sortField", normalizedSortField);
        model.addAttribute("sortDir", normalizedSortDir);
        model.addAttribute("bookInstances", instancePage);
        model.addAttribute("totalPages", instancePage.getTotalPages());
        model.addAttribute("totalItems", instancePage.getTotalElements());
    }

    /**
     * Builds a Spring redirect target to a copies view while preserving valid search, page, and sort state.
     */
    static String buildCopiesRedirect(String basePath, String search, Integer page, String sortField, String sortDir) {
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromPath(basePath)
                .queryParam("view", "copies");
        if (search != null && !search.trim().isEmpty()) {
            builder.queryParam("search", search.trim());
        }
        if (page != null && page >= 0) {
            builder.queryParam("page", page);
        }
        String validField = BookInstanceSpecification.normalizeSortField(sortField);
        String validDir = BookInstanceSpecification.normalizeSortDir(sortDir);
        if (validField != null && validDir != null) {
            builder.queryParam("sortField", validField);
            builder.queryParam("sortDir", validDir);
        }
        return "redirect:" + builder.encode().toUriString();
    }
}

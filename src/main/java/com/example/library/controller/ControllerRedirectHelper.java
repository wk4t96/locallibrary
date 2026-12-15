package com.example.library.controller;

import com.example.library.model.BookInstanceModel;
import com.example.library.service.BookInstanceService;
import com.example.library.service.BookInstanceSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.ui.Model;
import org.springframework.web.util.UriComponentsBuilder;

final class ControllerRedirectHelper {

    private static final int COPIES_PAGE_SIZE = 10;

    @FunctionalInterface
    private interface InstancePageFetcher {
        Page<BookInstanceModel> fetch(String sortField, String sortDir, Pageable pageable);
    }

    private ControllerRedirectHelper() {
    }

    static String normalizeBorrowedTab(String tab) {
        return "reserved".equals(tab) ? "reserved" : "borrowed";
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
        populateInstancePageModel(
                model,
                "bookInstances",
                (field, dir, pageable) -> bookInstanceService.getBookInstances(search, field, dir, pageable),
                search,
                page,
                sortField,
                sortDir);
    }

    /**
     * Loads the sorted, filtered page of borrowed or reserved BookInstanceModel for the admin view.
     */
    static void populateBorrowedModel(
            Model model,
            BookInstanceService bookInstanceService,
            String tab,
            String search,
            int page,
            String sortField,
            String sortDir) {
        String normalizedTab = normalizeBorrowedTab(tab);
        model.addAttribute("tab", normalizedTab);
        populateInstancePageModel(
                model,
                "borrowedInstances",
                (field, dir, pageable) -> bookInstanceService.getBorrowedOrReservedInstances(
                        normalizedTab, search, field, dir, pageable),
                search,
                page,
                sortField,
                sortDir);
    }

    private static void populateInstancePageModel(
            Model model,
            String listAttributeName,
            InstancePageFetcher fetcher,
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

        Page<BookInstanceModel> instancePage = fetcher.fetch(
                normalizedSortField, normalizedSortDir, PageRequest.of(safePage, COPIES_PAGE_SIZE));
        if (safePage > 0 && instancePage.isEmpty() && instancePage.getTotalPages() > 0) {
            safePage = instancePage.getTotalPages() - 1;
            instancePage = fetcher.fetch(
                    normalizedSortField, normalizedSortDir, PageRequest.of(safePage, COPIES_PAGE_SIZE));
        }

        if (search != null && !search.trim().isEmpty()) {
            model.addAttribute("search", search.trim());
        }
        model.addAttribute("currentPage", safePage);
        model.addAttribute("sortField", normalizedSortField);
        model.addAttribute("sortDir", normalizedSortDir);
        model.addAttribute(listAttributeName, instancePage);
        model.addAttribute("totalPages", instancePage.getTotalPages());
        model.addAttribute("totalItems", instancePage.getTotalElements());
    }

    /**
     * Builds a Spring redirect target to a copies view while preserving valid search, page, and sort state.
     */
    static String buildCopiesRedirect(String basePath, String search, Integer page, String sortField, String sortDir) {
        return buildInstanceRedirect(basePath, "view", "copies", search, page, sortField, sortDir);
    }

    /**
     * Builds a Spring redirect target to the admin borrowed/reserved view while preserving tab, search, page, and sort state.
     */
    static String buildBorrowedRedirect(
            String basePath, String tab, String search, Integer page, String sortField, String sortDir) {
        return buildInstanceRedirect(
                basePath, "tab", normalizeBorrowedTab(tab), search, page, sortField, sortDir);
    }

    private static String buildInstanceRedirect(
            String basePath,
            String primaryParamName,
            String primaryParamValue,
            String search,
            Integer page,
            String sortField,
            String sortDir) {
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromPath(basePath)
                .queryParam(primaryParamName, primaryParamValue);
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

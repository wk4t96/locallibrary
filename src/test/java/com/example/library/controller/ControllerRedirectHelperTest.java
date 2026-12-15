package com.example.library.controller;

import com.example.library.model.BookInstanceModel;
import com.example.library.service.BookInstanceService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ControllerRedirectHelperTest {

    @Test
    void buildCopiesRedirect_withoutOptionalParams() {
        String redirect = ControllerRedirectHelper.buildCopiesRedirect("/user/booking", null, null, null, null);
        assertEquals("redirect:/user/booking?view=copies", redirect);
    }

    @Test
    void buildCopiesRedirect_preservesSearchPageAndSort() {
        String redirect = ControllerRedirectHelper.buildCopiesRedirect(
                "/admin/catalog", "  小王子  ", 2, "dueDay", "desc");
        assertEquals(
                "redirect:/admin/catalog?view=copies&search=%E5%B0%8F%E7%8E%8B%E5%AD%90&page=2&sortField=dueDay&sortDir=desc",
                redirect);
    }

    @Test
    void buildCopiesRedirect_ignoresInvalidOptionalParams() {
        String redirect = ControllerRedirectHelper.buildCopiesRedirect(
                "/user/booking", "   ", -1, "unknownField", "invalid");
        assertEquals("redirect:/user/booking?view=copies", redirect);
    }

    @Test
    void populateCopiesModel_defaultsSortDirAndClampsEmptyTrailingPage() {
        BookInstanceService stubService = new BookInstanceService() {
            @Override
            public Page<BookInstanceModel> getBookInstances(
                    String search, String sortField, String sortDir, Pageable pageable) {
                assertEquals(" 小王子 ", search);
                assertEquals("title", sortField);
                assertEquals("asc", sortDir);
                if (pageable.getPageNumber() == 2) {
                    return new PageImpl<>(List.of(), PageRequest.of(2, 10), 11);
                }
                assertEquals(1, pageable.getPageNumber());
                return new PageImpl<>(List.of(new BookInstanceModel()), PageRequest.of(1, 10), 11);
            }
        };

        Model model = new ExtendedModelMap();
        ControllerRedirectHelper.populateCopiesModel(model, stubService, " 小王子 ", 2, "title", null);

        assertEquals(1, model.getAttribute("currentPage"));
        assertEquals("小王子", model.getAttribute("search"));
        assertEquals("title", model.getAttribute("sortField"));
        assertEquals("asc", model.getAttribute("sortDir"));
        assertEquals(2, model.getAttribute("totalPages"));
        assertEquals(11L, model.getAttribute("totalItems"));
    }

    @Test
    void populateCopiesModel_clearsInvalidSortField() {
        BookInstanceService stubService = new BookInstanceService() {
            @Override
            public Page<BookInstanceModel> getBookInstances(
                    String search, String sortField, String sortDir, Pageable pageable) {
                assertNull(search);
                assertNull(sortField);
                assertNull(sortDir);
                assertEquals(0, pageable.getPageNumber());
                return new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
            }
        };

        Model model = new ExtendedModelMap();
        ControllerRedirectHelper.populateCopiesModel(model, stubService, null, -3, "hack", "desc");

        assertEquals(0, model.getAttribute("currentPage"));
        assertNull(model.getAttribute("sortField"));
        assertNull(model.getAttribute("sortDir"));
    }
}

package com.example.library.controller;

import com.example.library.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.validation.Valid;
import java.util.Objects;

@Controller
public class UserController {
    @Autowired
    private UserService userService;

    @Autowired
    private com.example.library.service.BookService bookService;

    @Autowired
    private com.example.library.repository.ReservationRepository reservationRepository;

    @Autowired
    private com.example.library.service.ReservationService reservationService;

    @Autowired
    private com.example.library.repository.AuthorRepository authorRepository;

    @Autowired
    private com.example.library.repository.GenreRepository genreRepository;

    @Autowired
    private com.example.library.repository.LanguageRepository languageRepository;

    @Autowired
    private com.example.library.repository.BookInstanceRepository bookInstanceRepository;

    @Autowired
    private com.example.library.service.SystemLogService systemLogService;

    @Autowired
    private com.example.library.service.FavoriteService favoriteService;

    @Autowired
    private com.example.library.service.BookInstanceService bookInstanceService;

    // 前端：處理 GET 請求 /register，回傳(顯示)註冊頁面
    @GetMapping("/register")
    public String viewRegisterPage(Model model) {
        // model.addAttribute("name", "註冊")：用於傳遞變數到 template
        model.addAttribute("name", "註冊");

        // 2) 回傳視圖名稱(導向) register.html：前端的 <form> 用 th:object="${registerRequest}"
        // 綁定這個物件。
        // 原本是 "user"，現在改為 "registerRequest" (或者保持 "user" 變數名但放的是 Request
        // 物件，為了前端兼容性，這裡建議改 variable name 或者遷就前端)
        // 為了最小化前端改動，我們可以將屬性名仍叫 "user" 但放入 DTO，但 RegisterRequest 的欄位名必須對應 form field。
        // RegisterRequest has username, email, password, same as UserModel. So using
        // "user" as attribute name is fine.
        model.addAttribute("user", new com.example.library.dto.request.RegisterRequest());
        return "register";
    }

    @PostMapping("/register")
    public String registerProcess(
            @Valid @org.springframework.web.bind.annotation.ModelAttribute("user") com.example.library.dto.request.RegisterRequest registerRequest,
            BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            String message = Objects.requireNonNull(bindingResult.getFieldError()).getDefaultMessage();
            redirectAttributes.addFlashAttribute("error", message);
            return "redirect:/register";
        }
        userService.addUser(registerRequest); // 將 DTO 資料傳給 Service
        systemLogService.log("REG_PASSWORD", "新用戶註冊",
                "Username: " + registerRequest.getUsername() + ", Email: " + registerRequest.getEmail());
        return "redirect:/"; // 註冊成功後導回首頁
    }

    @GetMapping("/login")
    public String viewLoginPage() {
        if (userService.isLogin()) {
            return "redirect:/"; // <-- 導回首頁
        }
        return "login";
    }

    @GetMapping("/user/booking")
    public String userTicketing(
            @RequestParam(defaultValue = "copies") String view,
            @RequestParam(required = false) Long authorId,
            @RequestParam(required = false) Long genreId,
            @RequestParam(required = false) Long languageId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDir,
            Model model) {
        int safePage = Math.max(page, 0);
        model.addAttribute("view", view);
        model.addAttribute("currentPage", safePage);

        int pageSize = 10;
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(safePage,
                pageSize);

        if ("copies".equals(view)) {
            ControllerRedirectHelper.populateCopiesModel(model, bookInstanceService, search, page, sortField, sortDir);
        } else if ("authors".equals(view)) {
            org.springframework.data.domain.Page<com.example.library.model.AuthorModel> authorPage = authorRepository
                    .findAll(pageable);
            model.addAttribute("authors", authorPage);
            model.addAttribute("totalPages", authorPage.getTotalPages());
            model.addAttribute("totalItems", authorPage.getTotalElements());
        } else if ("genres".equals(view)) {
            org.springframework.data.domain.Page<com.example.library.model.GenreModel> genrePage = genreRepository
                    .findAll(pageable);
            model.addAttribute("genres", genrePage);
            model.addAttribute("totalPages", genrePage.getTotalPages());
            model.addAttribute("totalItems", genrePage.getTotalElements());
        } else if ("languages".equals(view)) {
            org.springframework.data.domain.Page<com.example.library.model.LanguageModel> languagePage = languageRepository
                    .findAll(pageable);
            model.addAttribute("languages", languagePage);
            model.addAttribute("totalPages", languagePage.getTotalPages());
            model.addAttribute("totalItems", languagePage.getTotalElements());
        } else if ("books".equals(view)) {
            org.springframework.data.domain.Page<com.example.library.model.BookModel> bookPage;
            if (authorId == null && genreId == null && languageId == null) {
                bookPage = bookService.findAll(pageable);
            } else {
                if (authorId != null)
                    bookPage = bookService.findByAuthorId(authorId, pageable);
                else if (genreId != null)
                    bookPage = bookService.findByGenreId(genreId, pageable);
                else
                    bookPage = bookService.findByLanguageId(languageId, pageable);
            }
            model.addAttribute("books", bookPage);
            model.addAttribute("totalPages", bookPage.getTotalPages());
            model.addAttribute("totalItems", bookPage.getTotalElements());
        } else if ("favorites".equals(view)) {
            if (!userService.isLogin()) {
                return "redirect:/login";
            }
            com.example.library.model.UserModel currentUser = userService.findUserByUsername(userService.getUsername());
            org.springframework.data.domain.Page<com.example.library.model.FavoriteModel> favoritePage = favoriteService
                    .getUserFavorites(currentUser, pageable);

            // Wrap favorite models to reuse book list view if possible, or create a list of
            // books
            // Ideally we want to pass a Page<BookModel> if the view expects that,
            // but here we are displaying favorites. Let's pass the favorite page
            // and in the view we can iterate over favorites and show the book details.
            // Or we can extract books.
            // To simplify using the SAME view structure, let's pass a list of favorites.
            // But the user requested:
            // "其介面與http://localhost:8080/user/booking?view=books相同即可"
            // The book list view expects `books` as a Page<BookModel>.
            // Converting Page<FavoriteModel> to Page<BookModel> is cleaner for reusing the
            // view logic,
            // but `books` table iterates `books.content`.

            // Let's create a new DTO or just pass the list of books derived from favorites?
            // Since we have pagination on favorites, we have a Page<FavoriteModel>.
            // We can map it.
            org.springframework.data.domain.Page<com.example.library.model.BookModel> bookPage = favoritePage
                    .map(com.example.library.model.FavoriteModel::getBook);

            model.addAttribute("books", bookPage);
            model.addAttribute("totalPages", bookPage.getTotalPages());
            model.addAttribute("totalItems", bookPage.getTotalElements());
            // We set view to favorites so the template knows to show it.
        }

        if (userService.isLogin()) {
            com.example.library.model.UserModel currentUser = userService.findUserByUsername(userService.getUsername());
            model.addAttribute("user", currentUser);

            // 獲取使用者已預約的書籍 ID 列表，用於前端隱藏預約按鈕
            java.util.List<Long> reservedBookIds = reservationRepository.findByBorrower(currentUser).stream()
                    .map(r -> r.getBookInstance().getBook().getId())
                    .collect(java.util.stream.Collectors.toList());
            model.addAttribute("reservedBookIds", reservedBookIds);

            // Get user favorite book IDs
            java.util.List<Long> favoriteBookIds = favoriteService.getUserFavoritesList(currentUser).stream()
                    .map(f -> f.getBook().getId())
                    .collect(java.util.stream.Collectors.toList());
            model.addAttribute("favoriteBookIds", favoriteBookIds);
        }

        return "booking";
    }

    @PostMapping("/user/favorite/toggle")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> toggleFavorite(@RequestParam Long bookId) {
        if (!userService.isLogin()) {
            return org.springframework.http.ResponseEntity.status(401).body("請先登入");
        }
        try {
            com.example.library.model.UserModel currentUser = userService.findUserByUsername(userService.getUsername());
            boolean isAdded = favoriteService.toggleFavorite(currentUser, bookId);
            java.util.Map<String, Object> response = new java.util.HashMap<>();
            response.put("success", true);
            response.put("isFavorite", isAdded);
            return org.springframework.http.ResponseEntity.ok(response);
        } catch (Exception e) {
            return org.springframework.http.ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // User-facing borrow/return endpoints are removed as per requirements.
    // Management is now handled by Admin/Staff via AdminController.

    @GetMapping("/user/borrowed")
    public String viewBorrowedBooks(
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "borrowed") String tab,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        if (!userService.isLogin()) {
            return "redirect:/login";
        }
        com.example.library.model.UserModel currentUser = userService.findUserByUsername(userService.getUsername());

        int pageSize = 10;
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page,
                pageSize);
        org.springframework.data.domain.Page<com.example.library.model.BookInstanceModel> instancePage;

        boolean hasSearch = search != null && !search.trim().isEmpty();
        String searchStr = hasSearch ? search.trim() : null;

        if ("reserved".equals(tab)) {
            if (hasSearch) {
                instancePage = bookInstanceRepository.findReservedByUserAndTitle(currentUser, searchStr, pageable);
                model.addAttribute("search", searchStr);
            } else {
                instancePage = bookInstanceRepository.findReservedByUser(currentUser, pageable);
            }
        } else {
            // Default to borrowed
            if (hasSearch) {
                instancePage = bookInstanceRepository.findByBorrowerAndTitle(currentUser, searchStr, pageable);
                model.addAttribute("search", searchStr);
            } else {
                instancePage = bookInstanceRepository.findByBorrower(currentUser, pageable);
            }
        }

        model.addAttribute("borrowedInstances", instancePage);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", instancePage.getTotalPages());
        model.addAttribute("totalItems", instancePage.getTotalElements());
        model.addAttribute("tab", tab);

        model.addAttribute("user", currentUser);

        // 獲取使用者已預約的書籍 ID 列表
        java.util.List<Long> reservedBookIds = reservationRepository.findByBorrower(currentUser).stream()
                .map(r -> r.getBookInstance().getBook().getId())
                .collect(java.util.stream.Collectors.toList());
        model.addAttribute("reservedBookIds", reservedBookIds);

        model.addAttribute("view", "borrowed");
        return "booking";
    }

    @PostMapping("/user/copy/reserve")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> reserveCopy(
            @RequestParam String instanceId,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate reserveDate) {
        if (!userService.isLogin())
            return org.springframework.http.ResponseEntity.status(401).body("請先登入");
        com.example.library.model.UserModel currentUser = userService.findUserByUsername(userService.getUsername());
        try {
            java.time.LocalDate finalReserveDate = (reserveDate != null) ? reserveDate : java.time.LocalDate.now();
            reservationService.reserveBook(instanceId, currentUser, finalReserveDate);
            systemLogService.log("BOOK_STATUS", "使用者預約書籍",
                    "副本 ID: " + instanceId + ", 使用者: " + currentUser.getUsername() + ", 預約日期: " + finalReserveDate);
            return org.springframework.http.ResponseEntity.ok().build();
        } catch (Exception e) {
            return org.springframework.http.ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/user/copy/cancel-reservation")
    public String cancelReservation(
            @RequestParam String instanceId,
            @RequestParam(required = false) String redirect,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDir) {
        if (!userService.isLogin())
            return "redirect:/login";
        com.example.library.model.UserModel currentUser = userService.findUserByUsername(userService.getUsername());
        // Verify ownership
        com.example.library.model.BookInstanceModel instance = bookInstanceRepository.findById(instanceId).orElse(null);
        if (instance != null && instance.getReservation() != null
                && instance.getReservation().getBorrower().getId().equals(currentUser.getId())) {
            reservationService.cancelReservation(instanceId);
            systemLogService.log("BOOK_STATUS", "使用者取消預約", "副本 ID: " + instanceId);
        }
        if ("borrowed".equals(redirect)) {
            return "redirect:/user/borrowed?tab=reserved";
        }
        return ControllerRedirectHelper.buildCopiesRedirect("/user/booking", search, page, sortField, sortDir);
    }

    @GetMapping("/user/notifications")
    public String userNotifications(Model model) {
        if (!userService.isLogin()) {
            return "redirect:/login";
        }
        com.example.library.model.UserModel currentUser = userService.findUserByUsername(userService.getUsername());
        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.LocalDate threeDaysFromNow = today.plusDays(3);

        java.util.List<com.example.library.model.BookInstanceModel> expiringInstances = bookInstanceRepository
                .findExpiringWithinRangeByUser(currentUser, threeDaysFromNow);

        java.util.List<String> messages = new java.util.ArrayList<>();
        for (com.example.library.model.BookInstanceModel instance : expiringInstances) {
            String bookTitle = instance.getBook() != null ? instance.getBook().getTitle() : "未知書籍";
            if (instance.getBorrower() != null && instance.getBorrower().getId().equals(currentUser.getId())) {
                // Borrowed notification
                java.time.LocalDate dueBack = instance.getDueBack();
                String dateStr = dueBack != null
                        ? dueBack.format(java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd"))
                        : "N/A";

                boolean isExpired = dueBack != null && (today.isEqual(dueBack) || today.isAfter(dueBack));
                String statusText = isExpired ? "已到期" : "即將到期";

                messages.add(currentUser.getUsername() + "您好，您借閱的書籍「" + bookTitle + "」於" + dateStr
                        + statusText + "，請您盡速歸還書籍；否則，本圖書館將停止您的權限。");
            } else if (instance.getReservation() != null
                    && instance.getReservation().getBorrower().getId().equals(currentUser.getId())) {
                // Reserved notification
                java.time.LocalDate reserveDate = instance.getReservation().getReserveDate();
                String dateStr = reserveDate != null
                        ? reserveDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd"))
                        : "N/A";

                boolean isExpired = reserveDate != null && (today.isEqual(reserveDate) || today.isAfter(reserveDate));
                String statusText = isExpired ? "已到期" : "即將到期";

                messages.add(currentUser.getUsername() + "您好，您預約的書籍「" + bookTitle + "」於" + dateStr
                        + "取書期限" + statusText + "，請您盡速前往取書；否則，系統將自動取消您的預約。");
            }
        }

        model.addAttribute("notifications", messages);
        model.addAttribute("user", currentUser);
        return "user_notifications";
    }

}

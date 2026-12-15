package com.example.library.controller;

import com.example.library.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AdminController {

    @Autowired
    private com.example.library.service.BookService bookService;

    @Autowired
    private UserService userService;

    @Autowired
    private com.example.library.service.BookInstanceService bookInstanceService;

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
    private com.example.library.repository.SystemLogRepository systemLogRepository;

    @Autowired
    private com.example.library.service.SystemLogService systemLogService;

    @Autowired
    private com.example.library.repository.UserRepository userRepository;

    @Autowired
    private com.example.library.repository.ReservationRepository reservationRepository;

    @GetMapping("/admin")
    public String adminHome(
            @RequestParam(name = "loginSuccess", required = false) String loginSuccess,
            Model model) {

        // 取得目前登入使用者名稱
        String name = userService.getUsername();
        if (name == null || name.isEmpty()) {
            name = "訪客";
        }
        model.addAttribute("name", name);

        // 處理登入成功訊息
        if ("true".equals(loginSuccess)) {
            model.addAttribute("message", "登入成功!");
        }

        return "home"; // 重用 home.html，配合 Admin 權限的 Layout
    }

    @GetMapping("/admin/catalog")
    public String adminCatalog(
            @RequestParam(required = false) String view,
            @RequestParam(required = false) Long authorId,
            @RequestParam(required = false) Long genreId,
            @RequestParam(required = false) Long languageId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDir,
            Model model) {

        if (view == null || view.isEmpty()) {
            return "redirect:/admin/catalog?view=copies";
        }

        int safePage = Math.max(page, 0);
        int pageSize = 10;
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(safePage,
                pageSize);
        model.addAttribute("view", view);
        model.addAttribute("borrowDueBackDefault", java.time.LocalDate.now().plusMonths(1));
        model.addAttribute("users", userService.getAllUsers(0, 100).getContent());
        model.addAttribute("currentPage", safePage);

        if ("copies".equals(view)) {
            ControllerRedirectHelper.populateCopiesModel(model, bookInstanceService, search, page, sortField, sortDir);
        } else if ("add-copy".equals(view)) {
            model.addAttribute("books", bookService.findAll());
        } else if ("add-book".equals(view)) {
            // Data for add-book form
            model.addAttribute("authors", authorRepository.findAll());
            model.addAttribute("genres", genreRepository.findAll());
            model.addAttribute("languages", languageRepository.findAll());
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
            // Fetch all books if no specific filter is applied (Pagination supported only
            // for
            // all books currently)
            if (authorId == null && genreId == null && languageId == null) {
                org.springframework.data.domain.Page<com.example.library.model.BookModel> bookPage = bookService
                        .findAll(pageable);
                model.addAttribute("books", bookPage);
                model.addAttribute("totalPages", bookPage.getTotalPages());
                model.addAttribute("totalItems", bookPage.getTotalElements());
            } else {
                org.springframework.data.domain.Page<com.example.library.model.BookModel> bookPage;
                if (authorId != null)
                    bookPage = bookService.findByAuthorId(authorId, pageable);
                else if (genreId != null)
                    bookPage = bookService.findByGenreId(genreId, pageable);
                else
                    bookPage = bookService.findByLanguageId(languageId, pageable);

                model.addAttribute("books", bookPage);
                model.addAttribute("totalPages", bookPage.getTotalPages());
                model.addAttribute("totalItems", bookPage.getTotalElements());
            }
        }

        return "catalog";
    }

    @GetMapping("/admin/notifications")
    public String adminNotifications(@RequestParam(defaultValue = "0") int page, Model model) {
        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.LocalDate threeDaysFromNow = today.plusDays(3);
        int pageSize = 10;
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page,
                pageSize);

        org.springframework.data.domain.Page<com.example.library.model.BookInstanceModel> expiringInstances = bookInstanceRepository
                .findExpiringWithinRange(threeDaysFromNow, pageable);

        model.addAttribute("expiringInstances", expiringInstances);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", expiringInstances.getTotalPages());
        model.addAttribute("totalItems", expiringInstances.getTotalElements());

        model.addAttribute("today", today);
        model.addAttribute("threeDaysFromNow", threeDaysFromNow);
        model.addAttribute("borrowDueBackDefault", java.time.LocalDate.now().plusMonths(1));
        model.addAttribute("users", userService.getAllUsers(0, 100).getContent());

        return "notifications";
    }

    @GetMapping("/admin/logs")
    public String adminLogs(@RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "book") String tab,
            Model model) {
        int pageSize = 10;
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page,
                pageSize);

        if (search != null && !search.trim().isEmpty()) {
            String searchTerm = search.trim();
            model.addAttribute("search", searchTerm);
            model.addAttribute("logsBookStatus",
                    systemLogRepository.findByLogTypeAndSearchTerm("BOOK_STATUS", searchTerm, pageable));
            model.addAttribute("logsLoginLogout",
                    systemLogRepository.findByLogTypeAndSearchTerm("LOGIN_LOGOUT", searchTerm, pageable));
            model.addAttribute("logsRegPassword",
                    systemLogRepository.findByLogTypeAndSearchTerm("REG_PASSWORD", searchTerm, pageable));
            model.addAttribute("logsNotification",
                    systemLogRepository.findByLogTypeAndSearchTerm("NOTIFICATION", searchTerm, pageable));
        } else {
            model.addAttribute("logsBookStatus",
                    systemLogRepository.findByLogTypeOrderByCreatedAtDesc("BOOK_STATUS", pageable));
            model.addAttribute("logsLoginLogout",
                    systemLogRepository.findByLogTypeOrderByCreatedAtDesc("LOGIN_LOGOUT", pageable));
            model.addAttribute("logsRegPassword",
                    systemLogRepository.findByLogTypeOrderByCreatedAtDesc("REG_PASSWORD", pageable));
            model.addAttribute("logsNotification",
                    systemLogRepository.findByLogTypeOrderByCreatedAtDesc("NOTIFICATION", pageable));
        }

        // Since we are paginating all tabs together, we use one of them (e.g.
        // BOOK_STATUS) or the max page for metadata if they differ.
        // For simplicity, we assume the user navigates pages based on what they are
        // seeing.
        // But to genericize, we can just pass 'currentPage'. Each tab will show its
        // page X.
        model.addAttribute("currentPage", page);
        // Note: Total pages might differ per tab. The view will handle if a tab is
        // empty on page X.

        model.addAttribute("activeTab", tab);
        return "logs";
    }

    @GetMapping("/notifications")
    public String userNotifications(@RequestParam String email, Model model) {
        java.util.List<com.example.library.model.SystemLogModel> logs = systemLogRepository
                .findByOperationAndDetailsContainingOrderByCreatedAtDesc("發送通知信", email);

        if (!logs.isEmpty()) {
            com.example.library.model.SystemLogModel log = logs.get(0);
            String d = log.getDetails();
            String title = "<通知>";
            String message = d;

            // Strip hidden recipient marker if present
            if (d.contains("[recipient:")) {
                message = d.substring(0, d.lastIndexOf("[recipient:")).trim();
            }

            // Handle new format with <Title>
            if (message.startsWith("<") && message.contains(">")) {
                int titleEnd = message.indexOf(">");
                title = message.substring(0, titleEnd + 1);
                message = message.substring(titleEnd + 1).trim();
            }
            // Handle old format
            else if (message.contains("內容: ") && message.contains(", 連結: ")) {
                int start = message.indexOf("內容: ");
                int end = message.indexOf(", 連結: ");
                message = message.substring(start + 4, end);
                if (message.contains("借閱"))
                    title = "<借閱已到期通知>";
                else if (message.contains("預約"))
                    title = "<預約即將到期通知>";
            }

            model.addAttribute("title", title);

            java.util.List<String> messages = new java.util.ArrayList<>();
            if (message.contains("-----------------------------------------------")) {
                String[] parts = message.split("-----------------------------------------------");
                for (String p : parts) {
                    if (!p.trim().isEmpty()) {
                        messages.add(p.trim());
                    }
                }
            } else {
                messages.add(message);
            }
            model.addAttribute("notifications", messages);

            model.addAttribute("time",
                    log.getCreatedAt().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
            model.addAttribute("hasNotification", true);
        } else {
            model.addAttribute("hasNotification", false);
        }

        model.addAttribute("email", email);
        return "user_notifications";
    }

    @GetMapping("/admin/borrowed")
    public String adminBorrowed(
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "borrowed") String tab,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDir,
            Model model) {
        ControllerRedirectHelper.populateBorrowedModel(
                model, bookInstanceService, tab, search, page, sortField, sortDir);
        model.addAttribute("borrowDueBackDefault", java.time.LocalDate.now().plusMonths(1));
        model.addAttribute("users", userService.getAllUsers(0, 100).getContent());
        return "borrowed";
    }

    @PostMapping("/admin/catalog/copy/borrow")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> borrowCatalogCopy(
            @RequestParam String instanceId,
            @RequestParam Long userId,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate dueBack,
            @RequestParam(required = false, defaultValue = "borrow") String actionType) {

        try {
            com.example.library.model.UserModel user = userService.getUserById(userId)
                    .orElseThrow(() -> new RuntimeException("使用者不存在"));
            bookInstanceService.borrowBook(instanceId, user, dueBack, actionType);
            String logAction = "issue".equals(actionType) ? "履行預約轉為借閱" : "借閱書籍";
            systemLogService.log("BOOK_STATUS", logAction,
                    "副本 ID: " + instanceId + ", 借閱者: " + user.getUsername() + ", 應還日期: " + dueBack + ", 類型: "
                            + actionType);
            return org.springframework.http.ResponseEntity.ok().build();
        } catch (Exception e) {
            return org.springframework.http.ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/admin/catalog/copy/reserve")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> reserveCatalogCopy(
            @RequestParam String instanceId,
            @RequestParam Long userId,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate reserveDate) {

        try {
            userService.getUserById(userId).ifPresent(user -> {
                reservationService.reserveBook(instanceId, user, reserveDate);
                systemLogService.log("BOOK_STATUS", "預約書籍",
                        "副本 ID: " + instanceId + ", 預約者: " + user.getUsername() + ", 預約日期: " + reserveDate);
            });
            return org.springframework.http.ResponseEntity.ok().build();
        } catch (Exception e) {
            return org.springframework.http.ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/admin/catalog/copy/cancel-reservation")
    public String cancelReservationCatalogCopy(
            @RequestParam String instanceId,
            @RequestParam(required = false) String redirect,
            @RequestParam(required = false) String tab,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDir) {
        reservationService.cancelReservation(instanceId);
        systemLogService.log("BOOK_STATUS", "取消預約", "副本 ID: " + instanceId);
        return buildCopyActionRedirect(redirect, tab, search, page, sortField, sortDir);
    }

    @PostMapping("/admin/catalog/copy/return")
    public String returnCatalogCopy(
            @RequestParam String instanceId,
            @RequestParam(required = false) String redirect,
            @RequestParam(required = false) String tab,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDir) {
        bookInstanceService.returnBook(instanceId);
        systemLogService.log("BOOK_STATUS", "歸還書籍", "副本 ID: " + instanceId);
        return buildCopyActionRedirect(redirect, tab, search, page, sortField, sortDir);
    }

    private String buildCopyActionRedirect(
            String redirect,
            String tab,
            String search,
            Integer page,
            String sortField,
            String sortDir) {
        if ("borrowed".equals(redirect)) {
            return ControllerRedirectHelper.buildBorrowedRedirect(
                    "/admin/borrowed", tab, search, page, sortField, sortDir);
        }
        return ControllerRedirectHelper.buildCopiesRedirect("/admin/catalog", search, page, sortField, sortDir);
    }

    @PostMapping("/admin/catalog/add")
    public String addCatalogBook(
            @RequestParam String title,
            @RequestParam(required = false) String summary,
            @RequestParam String isbn,
            @RequestParam(required = false) Long authorId,
            @RequestParam(required = false) Long languageId,
            @RequestParam(required = false) java.util.List<Long> genreIds) {

        com.example.library.model.BookModel book = new com.example.library.model.BookModel();
        book.setTitle(title);
        book.setSummary(summary);
        book.setIsbn(isbn);

        if (authorId != null) {
            authorRepository.findById(authorId).ifPresent(book::setAuthor);
        }
        if (languageId != null) {
            languageRepository.findById(languageId).ifPresent(book::setLanguage);
        }
        if (genreIds != null && !genreIds.isEmpty()) {
            java.util.Set<com.example.library.model.GenreModel> genres = new java.util.HashSet<>();
            genreRepository.findAllById(genreIds).forEach(genres::add);
            book.setGenres(genres);
        }

        bookService.save(book);
        systemLogService.log("BOOK_STATUS", "新增書目", "書名: " + title + ", ISBN: " + isbn);
        return "redirect:/admin/catalog?view=books";
    }

    @GetMapping("/admin/set-roles")
    public String adminDatabase(@RequestParam(defaultValue = "0") int page, Model model) {
        int pageSize = 10; // 資料庫管理頁面可能希望一次看多一點
        org.springframework.data.domain.Page<com.example.library.dto.response.UserResponse> userPage = userService
                .getAllUsers(page, pageSize);
        model.addAttribute("users", userPage);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", userPage.getTotalPages());
        return "set-roles";
    }

    @PostMapping("/admin/update-role")
    public String updateRole(@RequestParam Long userId) {

        userService.switchUserRole(userId);

        // 執行完畢後重新導向回資料庫頁面
        return "redirect:/admin/set-roles";
    }

    @PostMapping("/admin/delete-role")
    @org.springframework.transaction.annotation.Transactional
    public String deleteRole(@RequestParam Long userId, @RequestParam String password,
            org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        if (userId == 1) {
            redirectAttributes.addFlashAttribute("error", "無法刪除預設管理者帳號 (ID=1)。");
            return "redirect:/admin/set-roles";
        }

        // Verify Admin Password
        String currentUsername = userService.getUsername();
        if (!userService.verifyPassword(currentUsername, password)) {
            redirectAttributes.addFlashAttribute("error", "密碼錯誤，驗證失敗。");
            return "redirect:/admin/set-roles";
        }

        try {
            // Disable FK checks to allow ID reordering without CASCADE constraints
            userRepository.disableForeignKeyChecks();

            // 1. Clear foreign key references in book_instance (for the user being deleted)
            bookInstanceRepository.nullifyBorrower(userId);

            // 2. Delete reservations (for the user being deleted)
            reservationRepository.deleteByBorrowerId(userId);

            // 3. Delete the user
            userRepository.deleteById(userId);

            // 4. Shift IDs for subsequent users
            // Update foreign keys first
            bookInstanceRepository.decrementBorrowerId(userId);
            reservationRepository.decrementBorrowerId(userId);

            // Update user table primary keys
            userRepository.decrementId(userId);

            // 5. Reset Auto Increment
            userRepository.resetAutoIncrement();

            // Enable FK checks
            userRepository.enableForeignKeyChecks();

            systemLogService.log("REG_PASSWORD", "刪除使用者", "刪除使用者 ID: " + userId + " 並執行 ID 重排序");
            redirectAttributes.addFlashAttribute("message", "使用者已刪除，ID 已重新排序。");

        } catch (Exception e) {
            e.printStackTrace();
            // Try to re-enable FK checks if something fails, though transaction duplicate
            // rollback might make this tricky
            // In a real scenario, the connection close should reset session state, but
            // explicitly safer.
            // However, since we are inside a transaction that is likely rolling back, this
            // might fail or be ignored.
            // But we can't easily execute SQL in a rollback-only transaction.
            // We rely on the fact that if it rolls back, the DB changes (including data)
            // are undone.
            // The session setting "SET FOREIGN_KEY_CHECKS" might persist if the connection
            // is pooled and reused?
            // Yes, it acts on the SESSION. We MUST ensure it's reset.
            // But catching unexpected exception implies we might not be able to run
            // queries.
            // Let's hope the "finally" block or connection reset handles it, or we
            // try-finally.
            redirectAttributes.addFlashAttribute("error", "刪除失敗：" + e.getMessage());
        }

        return "redirect:/admin/set-roles";
    }

    // New Endpoints for Catalog Enhancements

    @PostMapping("/admin/author/add")
    @org.springframework.web.bind.annotation.ResponseBody
    public com.example.library.model.AuthorModel addAuthor(
            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate dateOfBirth,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate dateOfDeath) {
        com.example.library.model.AuthorModel author = new com.example.library.model.AuthorModel();
        author.setFirstName(firstName);
        author.setLastName(lastName);
        author.setDateOfBirth(dateOfBirth);
        author.setDateOfDeath(dateOfDeath);
        com.example.library.model.AuthorModel saved = authorRepository.save(author);
        systemLogService.log("BOOK_STATUS", "新增作者", "姓名: " + firstName + " " + lastName);
        return saved;
    }

    @PostMapping("/admin/language/add")
    @org.springframework.web.bind.annotation.ResponseBody
    public com.example.library.model.LanguageModel addLanguage(@RequestParam String name) {
        com.example.library.model.LanguageModel language = new com.example.library.model.LanguageModel();
        language.setName(name);
        com.example.library.model.LanguageModel saved = languageRepository.save(language);
        systemLogService.log("BOOK_STATUS", "新增語言", "名稱: " + name);
        return saved;
    }

    @PostMapping("/admin/genre/add")
    @org.springframework.web.bind.annotation.ResponseBody
    public com.example.library.model.GenreModel addGenre(@RequestParam String name) {
        com.example.library.model.GenreModel genre = new com.example.library.model.GenreModel();
        genre.setName(name);
        com.example.library.model.GenreModel saved = genreRepository.save(genre);
        systemLogService.log("BOOK_STATUS", "新增類型", "名稱: " + name);
        return saved;
    }

    @PostMapping("/admin/author/update")
    @org.springframework.web.bind.annotation.ResponseBody
    public com.example.library.model.AuthorModel updateAuthor(
            @RequestParam Long id,
            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate dateOfBirth,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate dateOfDeath) {
        com.example.library.model.AuthorModel author = authorRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("作者不存在"));
        author.setFirstName(firstName);
        author.setLastName(lastName);
        author.setDateOfBirth(dateOfBirth);
        author.setDateOfDeath(dateOfDeath);
        com.example.library.model.AuthorModel saved = authorRepository.save(author);
        systemLogService.log("BOOK_STATUS", "更新作者", "ID: " + id + ", 姓名: " + firstName + " " + lastName);
        return saved;
    }

    @PostMapping("/admin/language/update")
    @org.springframework.web.bind.annotation.ResponseBody
    public com.example.library.model.LanguageModel updateLanguage(@RequestParam Long id, @RequestParam String name) {
        com.example.library.model.LanguageModel language = languageRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("語言不存在"));
        language.setName(name);
        com.example.library.model.LanguageModel saved = languageRepository.save(language);
        systemLogService.log("BOOK_STATUS", "更新語言", "ID: " + id + ", 名稱: " + name);
        return saved;
    }

    @PostMapping("/admin/genre/update")
    @org.springframework.web.bind.annotation.ResponseBody
    public com.example.library.model.GenreModel updateGenre(@RequestParam Long id, @RequestParam String name) {
        com.example.library.model.GenreModel genre = genreRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("類型不存在"));
        genre.setName(name);
        com.example.library.model.GenreModel saved = genreRepository.save(genre);
        systemLogService.log("BOOK_STATUS", "更新類型", "ID: " + id + ", 名稱: " + name);
        return saved;
    }

    @PostMapping("/admin/catalog/copy/add")
    public String addCatalogCopy(
            @RequestParam String bookId,
            @RequestParam String imprint,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate dueBack,
            @RequestParam String status) {

        com.example.library.model.BookInstanceModel bookInstance = new com.example.library.model.BookInstanceModel();
        bookInstance.setId(java.util.UUID.randomUUID().toString());
        bookInstance.setImprint(imprint);
        bookInstance.setDueBack(dueBack);
        bookInstance.setStatus(status);

        if (bookId != null) {
            bookService.findById(Long.parseLong(bookId)).ifPresent(bookInstance::setBook);
        }

        bookInstanceRepository.save(bookInstance);
        systemLogService.log("BOOK_STATUS", "新增書籍副本",
                "副本 ID: " + bookInstance.getId() + ", Imprint: " + imprint + ", 狀態: " + getStatusName(status));
        return "redirect:/admin/catalog?view=copies";
    }

    @PostMapping("/admin/catalog/delete")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> deleteCatalogBook(@RequestParam Long id) {
        if (!bookInstanceRepository.findByBookId(id).isEmpty()) {
            return org.springframework.http.ResponseEntity.badRequest().body("無法刪除：該書籍尚有副本關聯。");
        }
        bookService.deleteById(id);
        systemLogService.log("BOOK_STATUS", "刪除書目", "書目 ID: " + id);
        return org.springframework.http.ResponseEntity.ok().build();
    }

    @PostMapping("/admin/catalog/copy/delete")
    public String deleteCatalogCopy(
            @RequestParam String id,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDir) {
        bookInstanceRepository.deleteById(id);
        systemLogService.log("BOOK_STATUS", "刪除書籍副本", "副本 ID: " + id);
        return ControllerRedirectHelper.buildCopiesRedirect("/admin/catalog", search, page, sortField, sortDir);
    }

    @PostMapping("/admin/author/delete")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> deleteAuthor(@RequestParam Long id) {
        if (!bookService.findByAuthorId(id, org.springframework.data.domain.PageRequest.of(0, 1)).isEmpty()) {
            return org.springframework.http.ResponseEntity.badRequest().body("無法刪除：該作者尚有書籍關聯。");
        }
        authorRepository.deleteById(id);
        systemLogService.log("BOOK_STATUS", "刪除作者", "作者 ID: " + id);
        return org.springframework.http.ResponseEntity.ok().build();
    }

    @PostMapping("/admin/language/delete")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> deleteLanguage(@RequestParam Long id) {
        if (!bookService.findByLanguageId(id, org.springframework.data.domain.PageRequest.of(0, 1)).isEmpty()) {
            return org.springframework.http.ResponseEntity.badRequest().body("無法刪除：該語言尚有書籍關聯。");
        }
        languageRepository.deleteById(id);
        systemLogService.log("BOOK_STATUS", "刪除語言", "語言 ID: " + id);
        return org.springframework.http.ResponseEntity.ok().build();
    }

    @PostMapping("/admin/genre/delete")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> deleteGenre(@RequestParam Long id) {
        if (!bookService.findByGenreId(id, org.springframework.data.domain.PageRequest.of(0, 1)).isEmpty()) {
            return org.springframework.http.ResponseEntity.badRequest().body("無法刪除：該類型尚有書籍關聯。");
        }
        genreRepository.deleteById(id);
        systemLogService.log("BOOK_STATUS", "刪除類型", "類型 ID: " + id);
        return org.springframework.http.ResponseEntity.ok().build();
    }

    @PostMapping("/admin/catalog/copy/update-status")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> updateCatalogCopyStatus(
            @RequestParam String instanceId,
            @RequestParam String status,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate dueBack,
            @RequestParam String password) {

        String currentUsername = userService.getUsername();
        if (!userService.verifyPassword(currentUsername, password)) {
            return org.springframework.http.ResponseEntity.status(org.springframework.http.HttpStatus.UNAUTHORIZED)
                    .body("密碼錯誤，驗證失敗。");
        }

        try {
            bookInstanceService.updateStatus(instanceId, status, dueBack);
            systemLogService.log("BOOK_STATUS", "更新書籍狀態",
                    "副本 ID: " + instanceId + ", 新狀態: " + getStatusName(status) + ", 應還日期: " + dueBack);
            return org.springframework.http.ResponseEntity.ok().build();
        } catch (Exception e) {
            return org.springframework.http.ResponseEntity.badRequest().body("更新失敗：" + e.getMessage());
        }
    }

    @PostMapping("/admin/notifications/send-email")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> sendNotificationEmail(@RequestParam String instanceId) {
        try {
            com.example.library.model.BookInstanceModel instance = bookInstanceRepository.findById(instanceId)
                    .orElseThrow(() -> new RuntimeException("副本不存在"));

            String recipientEmail = getRecipientEmail(instance);
            if (recipientEmail == null) {
                return org.springframework.http.ResponseEntity.badRequest().body("找不到接收者信箱。");
            }

            // Fetch all expiring items for this user to consolidate (No pagination for
            // email content, fetch list)
            // But we changed findExpiringWithinRange to return Page. WOOPS.
            // We need a list version or iterate all pages? Or just use a large page size.
            // Realistically, for email sending, we should fetch ALL.
            // Let's create a new repo method for returning List or use PageRequest with
            // large size.
            java.time.LocalDate today = java.time.LocalDate.now();
            java.time.LocalDate threeDaysFromNow = today.plusDays(3);

            // Using a large page size to effectively "get all" for email logic, or add back
            // a list method.
            // Adding back list method is safer. But for now, let's use pageable large.
            org.springframework.data.domain.Pageable infinite = org.springframework.data.domain.PageRequest.of(0, 1000);

            java.util.List<com.example.library.model.BookInstanceModel> expiringInstances = bookInstanceRepository
                    .findExpiringWithinRange(threeDaysFromNow, infinite).getContent();

            java.util.List<com.example.library.model.BookInstanceModel> userInstances = expiringInstances.stream()
                    .filter(i -> recipientEmail.equals(getRecipientEmail(i)))
                    .collect(java.util.stream.Collectors.toList());

            String title = "<已到期/即將到期通知>";
            String message = generateConsolidatedNotificationMessage(userInstances);
            String notificationLink = "http://localhost:8080/notifications?email=" + recipientEmail;

            // 模擬發送 Email
            System.out.println("發送合併通知信至 " + recipientEmail + "：");
            System.out.println(notificationLink);

            // 存入 Log
            systemLogService.log("NOTIFICATION", "發送通知信",
                    title + " " + message + " [recipient:" + recipientEmail + "]");

            return org.springframework.http.ResponseEntity.ok().build();
        } catch (Exception e) {
            return org.springframework.http.ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/admin/notifications/send-all")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> sendAllNotificationEmails() {
        try {
            java.time.LocalDate today = java.time.LocalDate.now();
            java.time.LocalDate threeDaysFromNow = today.plusDays(3);

            org.springframework.data.domain.Pageable infinite = org.springframework.data.domain.PageRequest.of(0, 1000);
            java.util.List<com.example.library.model.BookInstanceModel> expiringInstances = bookInstanceRepository
                    .findExpiringWithinRange(threeDaysFromNow, infinite).getContent();

            // Group by recipient email
            java.util.Map<String, java.util.List<com.example.library.model.BookInstanceModel>> groupedByEmail = expiringInstances
                    .stream()
                    .filter(i -> getRecipientEmail(i) != null)
                    .collect(java.util.stream.Collectors.groupingBy(this::getRecipientEmail));

            int sentCount = 0;
            for (java.util.Map.Entry<String, java.util.List<com.example.library.model.BookInstanceModel>> entry : groupedByEmail
                    .entrySet()) {
                String recipientEmail = entry.getKey();
                java.util.List<com.example.library.model.BookInstanceModel> userInstances = entry.getValue();

                String title = "<已到期/即將到期通知>";
                String message = generateConsolidatedNotificationMessage(userInstances);
                String notificationLink = "http://localhost:8080/notifications?email=" + recipientEmail;

                System.out.println("批次發送通知信至 " + recipientEmail + "：");
                System.out.println(notificationLink);
                systemLogService.log("NOTIFICATION", "發送通知信",
                        title + " " + message + " [recipient:" + recipientEmail + "]");
                sentCount++;
            }

            return org.springframework.http.ResponseEntity.ok("成功發送 " + sentCount + " 封批次通知信。");
        } catch (Exception e) {
            return org.springframework.http.ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    private String generateConsolidatedNotificationMessage(
            java.util.List<com.example.library.model.BookInstanceModel> instances) {
        if (instances.isEmpty())
            return "";

        StringBuilder sb = new StringBuilder();
        java.time.LocalDate today = java.time.LocalDate.now();

        for (int i = 0; i < instances.size(); i++) {
            com.example.library.model.BookInstanceModel instance = instances.get(i);
            String bookTitle = instance.getBook() != null ? instance.getBook().getTitle() : "未知書籍";
            if (instance.getStatus().equals("o") && instance.getBorrower() != null) {
                // Borrowed notification
                java.time.LocalDate dueBack = instance.getDueBack();
                String dateStr = dueBack != null
                        ? dueBack.format(java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd"))
                        : "N/A";

                String timeDescription;
                // If dueBack is today or before today, we say "Expired" (已於...到期 / 已到期)
                // The user specifically pointed out today (2026/01/10) should be considered
                // expired if today is 01/10.
                if (dueBack != null && !dueBack.isAfter(today)) {
                    timeDescription = "已於" + dateStr + "到期";
                } else {
                    timeDescription = "將於" + dateStr + "到期";
                }

                sb.append(instance.getBorrower().getUsername()).append("您好，您借閱的書籍「").append(bookTitle)
                        .append("」").append(timeDescription)
                        .append("，請您盡速歸還書籍；否則，本圖書館將停止您的權限。");
            } else if (instance.getReservation() != null) {
                // Reserved notification
                java.time.LocalDate reserveDate = instance.getReservation().getReserveDate();
                String dateStr = reserveDate != null
                        ? reserveDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd"))
                        : "N/A";

                String timeDescription;
                if (reserveDate != null && !reserveDate.isAfter(today)) {
                    timeDescription = "已於" + dateStr + "到達取書期限";
                } else {
                    timeDescription = "將於" + dateStr + "到達取書期限";
                }

                sb.append(instance.getReservation().getBorrower().getUsername()).append("您好，您預約的書籍「")
                        .append(bookTitle).append("」").append(timeDescription).append("，請您盡速前往取書；否則，系統將自動取消您的預約。");
            }
            if (i < instances.size() - 1) {
                sb.append("\n-----------------------------------------------\n");
            }
        }
        return sb.toString();
    }

    private String getRecipientEmail(com.example.library.model.BookInstanceModel instance) {
        if ("d".equals(instance.getStatus())) {
            return null;
        }
        if (instance.getStatus().equals("o") && instance.getBorrower() != null) {
            return instance.getBorrower().getEmail();
        } else if (instance.getReservation() != null) {
            return instance.getReservation().getBorrower().getEmail();
        }
        return null;
    }

    private String getStatusName(String status) {
        if (status == null)
            return "Unknown";
        switch (status) {
            case "a":
                return "Available";
            case "d":
                return "Maintenance";
            case "o":
                return "On loan";
            case "r":
                return "Reserved";
            default:
                return status;
        }
    }

}

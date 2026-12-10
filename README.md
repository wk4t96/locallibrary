# LocalLibrary 智慧圖書館系統 — 架構、登入流程與角色權限總覽

![LocalLibrary 架構、登入流程與角色權限總覽圖](docs/locallibrary_architecture_overview.png)

> [!NOTE]
> 本文件依專案實際程式碼盤點整理，主要對應 [SecurityConfig.java](src/main/java/com/example/library/config/SecurityConfig.java)、[MyAuthSuccessHandler.java](src/main/java/com/example/library/handler/MyAuthSuccessHandler.java)、[AdminController.java](src/main/java/com/example/library/controller/AdminController.java)、[UserController.java](src/main/java/com/example/library/controller/UserController.java) 與 [layout.html](src/main/resources/templates/layout.html)。

---

## 1. 技術棧與系統分層架構

- **後端框架**：Spring Boot `3.5.6`（Java 17）、Spring Web MVC、Spring Security 6、Spring Data JPA / Hibernate
- **前端視圖**：Thymeleaf + `thymeleaf-layout-dialect` + `thymeleaf-extras-springsecurity6` + Bootstrap 4.6.2
- **資料庫**：MySQL（`jdbc:mysql://localhost:3306/locallibrary`），共 9 個 Entity 與 8 個 Repository
- **預設啟動**：Port `8080`；[CreateAdminConfig.java](src/main/java/com/example/library/config/CreateAdminConfig.java) 會於啟動時檢查並自動建立預設管理員 `admin`（`admin@example.com` / `admin123`，`ROLE_ADMIN`）

```mermaid
flowchart LR
    UI["前端視圖層 (Thymeleaf / Bootstrap)"] --> SEC["安全與攔截層 (SecurityConfig / Handlers)"]
    SEC --> CTRL["控制器層 (6 Controllers)"]
    CTRL --> SVC["業務邏輯層 (Services)"]
    SVC --> REPO["資料存取層 (8 JPA Repositories)"]
    REPO --> DB["MySQL 資料庫 (9 Entities)"]
```

---

## 2. 登入、註冊、登出與密碼重設流程

```mermaid
flowchart TD
    Guest["未登入訪客"] --> Public["公開頁面: /, /home, /login, /register, /reset-password"]
    Guest -->|"GET /notifications?email=..."| PublicNotif["檢視最新通知信內容"]
    Guest -->|"POST /register"| Reg["驗證帳密/Email 唯一性 (密碼>=8碼含英數)"]
    Reg -->|"寫入 ROLE_USER + REG_PASSWORD Log"| HomeGuest["導向 /"]

    Public -->|"POST /login"| Auth["DaoAuthenticationProvider + CustomUserDetailsService"]
    Auth -->|"BCrypt 驗證失敗"| LoginErr["導向 /login?error"]
    Auth -->|"驗證成功"| Success["MyAuthSuccessHandler (寫入 LOGIN_LOGOUT Log)"]

    Success -->|"具備 ROLE_ADMIN"| AdminHome["導向 /admin?loginSuccess=true"]
    Success -->|"具備 ROLE_USER"| UserHome["導向 /?loginSuccess=true"]
    Success -->|"無有效角色"| LoginErr

    AdminHome -->|"GET /logout"| Logout["MyLogoutSuccessHandler (寫入登出 Log)"]
    UserHome -->|"GET /logout"| Logout
    Logout --> LoginOut["導向 /login?logout"]

    Public -->|"POST /reset-password"| ResetReq["設定 1 小時時效並於 Console 印出連結"]
    ResetReq -->|"GET/POST /change-password?email=..."| ResetDo["驗證時效與密碼規則並更新密碼"]
    ResetDo --> LoginPage["導向 login"]
```

---

## 3. 角色權限與功能對照表

> [!IMPORTANT]
> **權限實作補充**：[SecurityConfig.java](src/main/java/com/example/library/config/SecurityConfig.java#L70-L78) 將 `/admin/**` 嚴格限定為 `ROLE_ADMIN`，其餘未列入 `permitAll()` 的路徑（如 `/user/**`、`/maintenance/**`、`/catalog/**`）設為 `authenticated()`（登入即可存取）。前端選單則透過 [layout.html](src/main/resources/templates/layout.html#L32-L78) 的 `sec:authorize="hasRole('ADMIN')"` 與 `sec:authorize="hasRole('USER')"` 區隔兩者的專屬功能入口。

### A. 訪客（未登入）

| 模組 / 路徑 | 可檢視內容 | 可執行操作 | 限制說明 |
| :--- | :--- | :--- | :--- |
| 首頁 (`/`, `/home`) | 歡迎畫面（顯示「訪客」） | 導向登入／註冊 | 無法瀏覽館藏副本或個人資料 |
| 認證 (`/login`, `/register`) | 登入表單、註冊表單 | 登入、註冊新會員（預設 `ROLE_USER`） | 密碼須 >= 8 碼且含英數字 |
| 忘記密碼 (`/reset-password`, `/change-password`) | 重設申請表單與修改表單 | 申請重設密碼（Console 印出連結）、1 小時內修改密碼 | 超過 1 小時連結失效 |
| 公開通知 (`/notifications?email=...`) | 該信箱最近一筆「發送通知信」紀錄 | 檢視到期／即將到期明細 | 唯讀頁面 |

### B. 一般會員（`ROLE_USER`）

| 導覽列 / 路徑 | 可檢視內容 | 可執行操作 | 業務規則 / 限制 |
| :--- | :--- | :--- | :--- |
| 首頁 (`/`, `/home`) | 登入歡迎訊息與導覽列 | 進入各項會員功能 | 登入後由 `MyAuthSuccessHandler` 導向 `/?loginSuccess=true` |
| 預約專區 (`/user/booking`) | 副本清單（狀態、應還/維護日）、書目、作者、類別、語言列表 | 書名關鍵字搜尋、欄位排序、**預約副本**、**取消本人預約**、**加入/移除我的最愛** | 可預約 `a`/`d`/`o` 副本；預約日須晚於 `dueBack`；不可預約自己正借閱之副本；同名書限預約 1 本 |
| 我的最愛 (`/user/booking?view=favorites`) | 個人收藏書目列表（分頁） | 取消收藏 | 對應資料表 `favorite`（`user_id` + `book_id` 唯一） |
| 書目/作者詳情 (`/catalog/book/{id}`, `/catalog/author/{id}`) | 書籍摘要、ISBN、類別、語言、所有副本狀態、作者作品集 | 瀏覽詳情與返回列表 | 任一已登入角色皆可存取 |
| 我的借閱 (`/user/borrowed`) | 個人借閱中清單 (`tab=borrowed`) 與預約中清單 (`tab=reserved`) | 搜尋書名、於預約分頁**取消本人預約** | 借書與還書統一由管理員處理 |
| 我的通知 (`/user/notifications`) | 個人「已到期或 3 天內即將到期」之借閱與預約提醒 | 檢視即時統計通知 | 依資料庫即時查詢產生 |
| 會員資料維護 (`/maintenance`) | 個人帳號基本維護表單 | 變更密碼（驗證舊密碼）、變更 Email（6 位數驗證碼） | Email 驗證碼存於 Session 並輸出至後端 Console |

### C. 管理員（`ROLE_ADMIN`）

| 導覽列 / 路徑 | 可檢視內容 | 可執行操作 | 安全驗證 / 限制 |
| :--- | :--- | :--- | :--- |
| 管理員首頁 (`/admin`) | 共用 `home.html` 搭配 Admin 專屬導覽列 | 進入各項後台管理模組 | 登入後導向 `/admin?loginSuccess=true` |
| 書目管理區 (`/admin/catalog`) | 副本清單、書目、作者、類別、語言列表（分頁與搜尋） | **借出 (`borrow`)、履行預約 (`issue`)、代客預約、取消預約、歸還 (`return`)、刪除副本**；新增書目/副本；新增/編輯/刪除作者、類別、語言 | 修改副本狀態 (`a`/`d`) 須**輸入管理員密碼二次驗證**；有關聯書籍或副本時禁止刪除主檔 |
| 借閱中的書籍 (`/admin/borrowed`) | 全館所有 `On loan (o)` 副本、借閱者與應還日期 | 一鍵執行**歸還 (`Return`)** | 歸還後若有預約會同步更新 `dueBack` 為預約日 |
| 通知專區 (`/admin/notifications`) | 全館「已到期或 3 天內即將到期」借閱與預約副本（排除維護中 `d`） | **單筆寄發**或**一鍵批次合併寄發**通知信 | Console 模擬寄信並寫入 `NOTIFICATION` Log |
| 註冊者資料庫 (`/admin/set-roles`) | 分頁檢視所有註冊者（ID、帳號、Email、角色） | **切換角色** (`ROLE_USER` <-> `ROLE_ADMIN`)、**刪除使用者** | 禁止刪除 `ID=1` 預設管理員；刪除須**輸入管理員密碼二次驗證**，並清除關聯後重排 ID |
| Logs (`/admin/logs`) | 系統操作日誌：`BOOK_STATUS`、`LOGIN_LOGOUT`、`REG_PASSWORD`、`NOTIFICATION` | 依四大頁籤切換瀏覽與關鍵字搜尋 | 依建立時間倒序分頁顯示 |
| 管理員帳號維護 (`/maintenance`) | 帳號維護表單 | 變更自身密碼與 Email | 與會員共用 [MaintenanceController.java](src/main/java/com/example/library/controller/MaintenanceController.java) |

---

## 4. 書籍副本狀態機與核心資料模型

- **副本狀態碼**（[BookInstanceModel.java](src/main/java/com/example/library/model/BookInstanceModel.java)）：
  - `a`（`Available`）：可借閱；若同時存在 `ReservationModel`，前端顯示疊加狀態 `Reserved` 並同步預約日期。
  - `o`（`On loan`）：借出中，綁定 `borrower` 與 `dueBack`。
  - `d`（`Maintenance`）：維護中，不列入逾期通知寄發對象。
- **9 個核心 JPA Entity**：`UserModel` (`app_user`)、`BookModel` (`book`)、`BookInstanceModel` (`book_instance`)、`ReservationModel` (`reservation`)、`FavoriteModel` (`favorite`)、`SystemLogModel` (`system_log`)、`AuthorModel` (`author`)、`GenreModel` (`genre`)、`LanguageModel` (`language`)。

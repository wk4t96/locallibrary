-- ============================================================================
-- LocalLibrary 常用查詢與維護腳本
-- ============================================================================

USE `locallibrary`;

-- ============================================================================
-- 第一層：基礎單表查詢（由主檔表到交易/紀錄表，已去除重複）
-- ============================================================================

-- 1. 用戶資料
SELECT * FROM `app_user`;

-- 2. 作者、類別、語言（基礎主檔）
SELECT * FROM `author`;
SELECT * FROM `genre`;
SELECT * FROM `language`;

-- 3. 書籍與副本
SELECT * FROM `book`;
SELECT * FROM `book_genre`;
SELECT * FROM `book_instance`;

-- 4. 預約、收藏與系統日誌
SELECT * FROM `reservation`;
SELECT * FROM `favorite`;
SELECT * FROM `system_log`;


-- ============================================================================
-- 第二層：條件篩選與進階多表關聯查詢（JOIN）
-- ============================================================================

-- 5. 查詢書目完整資訊（書名、ISBN、作者、語言與所屬類別）
SELECT
    b.id AS book_id,
    b.title,
    b.isbn,
    CONCAT(a.first_name, ' ', a.last_name) AS author_name,
    l.name AS language_name,
    GROUP_CONCAT(g.name ORDER BY g.name SEPARATOR ', ') AS genres
FROM `book` b
LEFT JOIN `author` a ON b.author_id = a.id
LEFT JOIN `language` l ON b.language_id = l.id
LEFT JOIN `book_genre` bg ON b.id = bg.book_id
LEFT JOIN `genre` g ON bg.genre_id = g.id
GROUP BY b.id, b.title, b.isbn, author_name, l.name
ORDER BY b.id;

-- 6. 查詢所有書籍副本狀態、借閱人與預約人（status: a=可借閱, o=已借出, d=維護中）
SELECT
    bi.id AS instance_id,
    b.title AS book_title,
    bi.imprint,
    bi.status,
    bi.due_back,
    borrower.username AS borrower_username,
    reserver.username AS reserver_username,
    r.reserve_date
FROM `book_instance` bi
LEFT JOIN `book` b ON bi.book_id = b.id
LEFT JOIN `app_user` borrower ON bi.borrower_id = borrower.id
LEFT JOIN `reservation` r ON bi.id = r.instance_id
LEFT JOIN `app_user` reserver ON r.borrower_id = reserver.id
ORDER BY b.title, bi.status;

-- 7. 查詢所有預約紀錄明細
SELECT
    r.id AS reservation_id,
    u.username AS reserver,
    u.email,
    b.title AS book_title,
    bi.id AS instance_id,
    bi.status AS instance_status,
    r.reserve_date
FROM `reservation` r
INNER JOIN `app_user` u ON r.borrower_id = u.id
INNER JOIN `book_instance` bi ON r.instance_id = bi.id
LEFT JOIN `book` b ON bi.book_id = b.id
ORDER BY r.reserve_date ASC;

-- 8. 查詢用戶收藏書籍明細
SELECT
    f.id AS favorite_id,
    u.username,
    b.title AS book_title,
    b.isbn,
    f.created_at
FROM `favorite` f
INNER JOIN `app_user` u ON f.user_id = u.id
INNER JOIN `book` b ON f.book_id = b.id
ORDER BY u.username, f.created_at DESC;


-- ============================================================================
-- 第三層：彙總統計查詢（GROUP BY / COUNT）
-- ============================================================================

-- 9. 統計每本書的總副本數與各狀態數量
SELECT
    b.id AS book_id,
    b.title,
    COUNT(bi.id) AS total_copies,
    SUM(CASE WHEN bi.status = 'a' THEN 1 ELSE 0 END) AS available_copies,
    SUM(CASE WHEN bi.status = 'o' THEN 1 ELSE 0 END) AS on_loan_copies,
    SUM(CASE WHEN bi.status = 'd' THEN 1 ELSE 0 END) AS maintenance_copies
FROM `book` b
LEFT JOIN `book_instance` bi ON b.id = bi.book_id
GROUP BY b.id, b.title
ORDER BY b.id;

-- 10. 依日誌類型統計系統操作紀錄（最新在前）
SELECT
    log_type,
    COUNT(*) AS log_count,
    MAX(created_at) AS latest_log_at
FROM `system_log`
GROUP BY log_type
ORDER BY log_count DESC;


-- ============================================================================
-- 第四層：資料刪除與清空維護操作（預設註解以防誤刪，請單獨選取執行）
-- ============================================================================

-- [來自 library-query01.sql] 刪除指定測試帳號後再確認用戶列表
-- 注意：若該帳號仍有 book_instance / reservation / favorite 關聯，需先處理外鍵才能刪除
-- DELETE FROM `app_user` WHERE `username` IN ('yjchen');
-- SELECT * FROM `app_user`;

-- [來自 library-query.sql] 清空系統日誌表（會重置 AUTO_INCREMENT）
-- TRUNCATE TABLE `system_log`;

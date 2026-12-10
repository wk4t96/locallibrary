-- ============================================================================
-- 說明：
-- 1. 執行本腳本後，啟動 Spring Boot 專案時 CreateAdminConfig 會自動建立預設管理員：
--    帳號：admin / 密碼：admin123 (Email: admin@example.com, Role: ROLE_ADMIN)
-- ============================================================================

USE `locallibrary`;

-- 關閉外鍵檢查，確保建立過程順暢
SET FOREIGN_KEY_CHECKS = 0;

-- 1. 作者表 (AuthorModel)
CREATE TABLE IF NOT EXISTS `author` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `first_name` VARCHAR(255) NOT NULL,
    `last_name` VARCHAR(255) NOT NULL,
    `date_of_birth` DATE DEFAULT NULL,
    `date_of_death` DATE DEFAULT NULL,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. 類別表 (GenreModel)
CREATE TABLE IF NOT EXISTS `genre` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(255) NOT NULL,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_genre_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. 語言表 (LanguageModel)
CREATE TABLE IF NOT EXISTS `language` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(255) NOT NULL,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_language_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. 用戶表 (UserModel)
CREATE TABLE IF NOT EXISTS `app_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `username` VARCHAR(255) NOT NULL,
    `email` VARCHAR(255) NOT NULL,
    `password` VARCHAR(255) NOT NULL,
    `role` VARCHAR(255) NOT NULL DEFAULT 'ROLE_USER',
    `password_reset_expiry` DATETIME(6) DEFAULT NULL,
    `password_reset_sent_at` DATETIME(6) DEFAULT NULL,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username` (`username`),
    UNIQUE KEY `uk_user_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. 書籍表 (BookModel)
-- 註：已直接合併原 create-tables.sql 中 ALTER TABLE book MODIFY COLUMN isbn VARCHAR(20) 的設定，支援含連字號的 ISBN-13
CREATE TABLE IF NOT EXISTS `book` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `title` VARCHAR(255) NOT NULL,
    `summary` VARCHAR(1000) DEFAULT NULL,
    `isbn` VARCHAR(20) NOT NULL,
    `author_id` BIGINT DEFAULT NULL,
    `language_id` BIGINT DEFAULT NULL,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_book_isbn` (`isbn`),
    KEY `idx_book_author` (`author_id`),
    KEY `idx_book_language` (`language_id`),
    CONSTRAINT `fk_book_author` FOREIGN KEY (`author_id`) REFERENCES `author` (`id`),
    CONSTRAINT `fk_book_language` FOREIGN KEY (`language_id`) REFERENCES `language` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. 書籍與類別多對多關聯表 (BookModel @ManyToMany)
CREATE TABLE IF NOT EXISTS `book_genre` (
    `book_id` BIGINT NOT NULL,
    `genre_id` BIGINT NOT NULL,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`book_id`, `genre_id`),
    KEY `idx_bg_genre` (`genre_id`),
    CONSTRAINT `fk_bg_book` FOREIGN KEY (`book_id`) REFERENCES `book` (`id`),
    CONSTRAINT `fk_bg_genre` FOREIGN KEY (`genre_id`) REFERENCES `genre` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. 書籍副本表 (BookInstanceModel)
-- status: 'd' = Maintenance (維護中), 'o' = On loan (已借出), 'a' = Available (可借閱)
CREATE TABLE IF NOT EXISTS `book_instance` (
    `id` VARCHAR(255) NOT NULL,
    `imprint` VARCHAR(255) NOT NULL,
    `due_back` DATE DEFAULT NULL,
    `status` VARCHAR(1) DEFAULT 'd',
    `book_id` BIGINT DEFAULT NULL,
    `borrower_id` BIGINT DEFAULT NULL,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_bi_book` (`book_id`),
    KEY `idx_bi_borrower` (`borrower_id`),
    CONSTRAINT `fk_bi_book` FOREIGN KEY (`book_id`) REFERENCES `book` (`id`),
    CONSTRAINT `fk_bi_borrower` FOREIGN KEY (`borrower_id`) REFERENCES `app_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. 預約表 (ReservationModel)
CREATE TABLE IF NOT EXISTS `reservation` (
    `id` VARCHAR(255) NOT NULL,
    `instance_id` VARCHAR(255) NOT NULL,
    `borrower_id` BIGINT NOT NULL,
    `reserve_date` DATE NOT NULL,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_res_instance` (`instance_id`),
    KEY `idx_res_borrower` (`borrower_id`),
    CONSTRAINT `fk_res_instance` FOREIGN KEY (`instance_id`) REFERENCES `book_instance` (`id`),
    CONSTRAINT `fk_res_borrower` FOREIGN KEY (`borrower_id`) REFERENCES `app_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. 收藏表 (FavoriteModel)
CREATE TABLE IF NOT EXISTS `favorite` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `book_id` BIGINT NOT NULL,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_fav_user_book` (`user_id`, `book_id`),
    KEY `idx_fav_book` (`book_id`),
    CONSTRAINT `fk_fav_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`),
    CONSTRAINT `fk_fav_book` FOREIGN KEY (`book_id`) REFERENCES `book` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. 系統日誌表 (SystemLogModel)
CREATE TABLE IF NOT EXISTS `system_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `operation` VARCHAR(255) NOT NULL,
    `details` TEXT,
    `admin_username` VARCHAR(255) DEFAULT NULL,
    `log_type` VARCHAR(255) DEFAULT NULL,
    `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 重新開啟外鍵檢查
SET FOREIGN_KEY_CHECKS = 1;

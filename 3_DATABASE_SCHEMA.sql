-- ============================================================
-- Lost & Found Portal - Database Schema (MySQL 8.0+)
-- Run: mysql -u root -p < 3_DATABASE_SCHEMA.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS lost_found CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE lost_found;

-- 1. USERS
CREATE TABLE IF NOT EXISTS users (
    user_id       INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(64)  NOT NULL,
    email         VARCHAR(100) NOT NULL UNIQUE,
    full_name     VARCHAR(100) NOT NULL,
    phone         VARCHAR(15),
    user_type     ENUM('STUDENT','ADMIN') NOT NULL DEFAULT 'STUDENT',
    reputation    INT NOT NULL DEFAULT 0 CHECK (reputation BETWEEN 0 AND 100),
    is_active     BOOLEAN NOT NULL DEFAULT TRUE,
    session_token VARCHAR(36),
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_users_username (username),
    INDEX idx_users_email    (email),
    INDEX idx_users_type     (user_type)
) ENGINE=InnoDB;

-- 2. STUDENTS
CREATE TABLE IF NOT EXISTS students (
    student_id    INT AUTO_INCREMENT PRIMARY KEY,
    user_id       INT NOT NULL UNIQUE,
    enrollment_no VARCHAR(20) NOT NULL UNIQUE,
    department    VARCHAR(50) NOT NULL,
    semester      INT NOT NULL CHECK (semester BETWEEN 1 AND 8),
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    INDEX idx_students_enrollment (enrollment_no)
) ENGINE=InnoDB;

-- 3. ADMINS
CREATE TABLE IF NOT EXISTS admins (
    admin_id   INT AUTO_INCREMENT PRIMARY KEY,
    user_id    INT NOT NULL UNIQUE,
    admin_code VARCHAR(20) NOT NULL UNIQUE,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 4. POSTS
CREATE TABLE IF NOT EXISTS posts (
    post_id       INT AUTO_INCREMENT PRIMARY KEY,
    user_id       INT NOT NULL,
    post_type     ENUM('LOST','FOUND') NOT NULL,
    title         VARCHAR(200) NOT NULL,
    description   TEXT NOT NULL,
    item_category VARCHAR(50) NOT NULL,
    item_color    VARCHAR(50),
    item_brand    VARCHAR(100),
    location_name VARCHAR(200),
    location_lat  DECIMAL(9,6),
    location_lng  DECIMAL(9,6),
    date_occurred DATE NOT NULL,
    keywords      TEXT,
    image_path    VARCHAR(500),
    post_status   ENUM('ACTIVE','MATCHED','CLOSED','ARCHIVED') NOT NULL DEFAULT 'ACTIVE',
    view_count    INT NOT NULL DEFAULT 0,
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    FULLTEXT INDEX ft_posts_keywords    (keywords),
    FULLTEXT INDEX ft_posts_description (description, title),
    INDEX idx_posts_type     (post_type),
    INDEX idx_posts_status   (post_status),
    INDEX idx_posts_category (item_category),
    INDEX idx_posts_date     (date_occurred),
    INDEX idx_posts_user     (user_id)
) ENGINE=InnoDB;

-- 5. LOST_POSTS (extends posts)
CREATE TABLE IF NOT EXISTS lost_posts (
    lost_post_id  INT AUTO_INCREMENT PRIMARY KEY,
    post_id       INT NOT NULL UNIQUE,
    reward_amount DECIMAL(10,2) DEFAULT 0.00,
    time_range    VARCHAR(100),
    search_area   VARCHAR(200),
    FOREIGN KEY (post_id) REFERENCES posts(post_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 6. FOUND_POSTS (extends posts)
CREATE TABLE IF NOT EXISTS found_posts (
    found_post_id INT AUTO_INCREMENT PRIMARY KEY,
    post_id       INT NOT NULL UNIQUE,
    find_date     DATE NOT NULL,
    finder_notes  TEXT,
    FOREIGN KEY (post_id) REFERENCES posts(post_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 7. MATCHES
CREATE TABLE IF NOT EXISTS matches (
    match_id           INT AUTO_INCREMENT PRIMARY KEY,
    lost_post_id       INT NOT NULL,
    found_post_id      INT NOT NULL,
    match_score        DECIMAL(5,2) NOT NULL CHECK (match_score BETWEEN 0 AND 100),
    match_reason       TEXT,
    algorithm_version  VARCHAR(10) NOT NULL DEFAULT '2.0',
    match_status       ENUM('SUGGESTED','CONFIRMED','REJECTED','RESOLVED') NOT NULL DEFAULT 'SUGGESTED',
    confirmed_by_user1 BOOLEAN NOT NULL DEFAULT FALSE,
    confirmed_by_user2 BOOLEAN NOT NULL DEFAULT FALSE,
    created_at         DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at        DATETIME,
    FOREIGN KEY (lost_post_id)  REFERENCES posts(post_id) ON DELETE CASCADE,
    FOREIGN KEY (found_post_id) REFERENCES posts(post_id) ON DELETE CASCADE,
    UNIQUE KEY uq_match_pair    (lost_post_id, found_post_id),
    INDEX idx_matches_status    (match_status),
    INDEX idx_matches_score     (match_score DESC),
    INDEX idx_matches_lost      (lost_post_id),
    INDEX idx_matches_found     (found_post_id)
) ENGINE=InnoDB;

-- 8. NOTIFICATIONS
CREATE TABLE IF NOT EXISTS notifications (
    notification_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id         INT NOT NULL,
    match_id        INT,
    notif_type      ENUM('NEW_MATCH','MESSAGE','POST_ACTIVITY','SYSTEM') NOT NULL,
    title           VARCHAR(200) NOT NULL,
    message         TEXT NOT NULL,
    is_read         BOOLEAN NOT NULL DEFAULT FALSE,
    action_url      VARCHAR(500),
    created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at         DATETIME,
    FOREIGN KEY (user_id)  REFERENCES users(user_id)    ON DELETE CASCADE,
    FOREIGN KEY (match_id) REFERENCES matches(match_id) ON DELETE SET NULL,
    INDEX idx_notif_user   (user_id),
    INDEX idx_notif_unread (user_id, is_read),
    INDEX idx_notif_time   (created_at DESC)
) ENGINE=InnoDB;

-- 9. MESSAGES
CREATE TABLE IF NOT EXISTS messages (
    message_id  INT AUTO_INCREMENT PRIMARY KEY,
    match_id    INT NOT NULL,
    sender_id   INT NOT NULL,
    receiver_id INT NOT NULL,
    content     TEXT NOT NULL,
    is_read     BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    read_at     DATETIME,
    FOREIGN KEY (match_id)    REFERENCES matches(match_id) ON DELETE CASCADE,
    FOREIGN KEY (sender_id)   REFERENCES users(user_id)   ON DELETE CASCADE,
    FOREIGN KEY (receiver_id) REFERENCES users(user_id)   ON DELETE CASCADE,
    INDEX idx_msg_match    (match_id),
    INDEX idx_msg_receiver (receiver_id, is_read),
    INDEX idx_msg_time     (created_at ASC)
) ENGINE=InnoDB;

-- 10. MATCH_QUEUE
CREATE TABLE IF NOT EXISTS match_queue (
    queue_id     INT AUTO_INCREMENT PRIMARY KEY,
    post_id      INT NOT NULL,
    enqueued_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed    BOOLEAN NOT NULL DEFAULT FALSE,
    processed_at DATETIME,
    FOREIGN KEY (post_id) REFERENCES posts(post_id) ON DELETE CASCADE,
    INDEX idx_queue_processed (processed, enqueued_at)
) ENGINE=InnoDB;

-- 11. AUDIT_LOG
CREATE TABLE IF NOT EXISTS audit_log (
    log_id      INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT NOT NULL,
    action      VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50),
    entity_id   INT,
    details     TEXT,
    ip_address  VARCHAR(45),
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
    INDEX idx_audit_user   (user_id),
    INDEX idx_audit_time   (created_at DESC),
    INDEX idx_audit_action (action)
) ENGINE=InnoDB;

-- ============================================================
-- SAMPLE DATA
-- ============================================================
INSERT INTO users (username, password_hash, email, full_name, user_type, reputation)
VALUES ('admin', SHA2('admin123', 256), 'admin@campus.edu', 'System Admin', 'ADMIN', 100);
INSERT INTO admins (user_id, admin_code) VALUES (LAST_INSERT_ID(), 'ADMIN001');

INSERT INTO users (username, password_hash, email, full_name, user_type, reputation)
VALUES ('student1', SHA2('password123', 256), 'student1@campus.edu', 'Alice Johnson', 'STUDENT', 10);
SET @s1 = LAST_INSERT_ID();
INSERT INTO students (user_id, enrollment_no, department, semester) VALUES (@s1, 'CS2021001', 'Computer Science', 4);

INSERT INTO users (username, password_hash, email, full_name, user_type, reputation)
VALUES ('student2', SHA2('password123', 256), 'student2@campus.edu', 'Bob Smith', 'STUDENT', 5);
SET @s2 = LAST_INSERT_ID();
INSERT INTO students (user_id, enrollment_no, department, semester) VALUES (@s2, 'CS2021002', 'Computer Science', 4);

INSERT INTO posts (user_id, post_type, title, description, item_category, item_color, item_brand,
                   location_name, location_lat, location_lng, date_occurred, keywords, post_status)
VALUES (@s1, 'LOST', 'Lost Black iPhone 12',
        'Lost my black iPhone 12 near library. It has a clear case with stickers.',
        'Electronics', 'Black', 'Apple', 'Main Library', 28.7041, 77.1025,
        CURDATE() - INTERVAL 1 DAY, 'iphone,black,phone,library,apple,case', 'ACTIVE');
INSERT INTO lost_posts (post_id, reward_amount, time_range, search_area)
VALUES (LAST_INSERT_ID(), 500.00, '2pm-4pm', 'Library block and cafeteria');

INSERT INTO posts (user_id, post_type, title, description, item_category, item_color, item_brand,
                   location_name, location_lat, location_lng, date_occurred, keywords, post_status)
VALUES (@s2, 'FOUND', 'Found Black iPhone Near Library',
        'Found a black iPhone near library entrance. Screen has a crack.',
        'Electronics', 'Black', 'Apple', 'Library Entrance', 28.7045, 77.1028,
        CURDATE() - INTERVAL 1 DAY, 'iphone,black,phone,library,apple,found', 'ACTIVE');
INSERT INTO found_posts (post_id, find_date, finder_notes)
VALUES (LAST_INSERT_ID(), CURDATE() - INTERVAL 1 DAY, 'Handed to campus security, room 101');

-- mini-library schema · 与 CASESPEC §3 保持一致
CREATE TABLE IF NOT EXISTS book (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    isbn             VARCHAR(20)  NOT NULL                COMMENT 'ISBN',
    title            VARCHAR(200) NOT NULL                COMMENT '书名',
    author           VARCHAR(100) NOT NULL                COMMENT '作者',
    total_copies     INT          NOT NULL DEFAULT 0      COMMENT '总册数',
    available_copies INT          NOT NULL DEFAULT 0      COMMENT '可借册数',
    status           VARCHAR(20)  NOT NULL DEFAULT 'ON_SHELF' COMMENT 'ON_SHELF|OFF_SHELF',
    gmt_create       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    gmt_modified     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_isbn (isbn)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书';

CREATE TABLE IF NOT EXISTS reader (
    id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    card_no      VARCHAR(20) NOT NULL                COMMENT '借书证号',
    name         VARCHAR(50) NOT NULL                COMMENT '姓名',
    phone        VARCHAR(20)                         COMMENT '手机号',
    status       VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE|FROZEN',
    gmt_create   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    gmt_modified DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_card_no (card_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='读者';

CREATE TABLE IF NOT EXISTS borrow_record (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    book_id     BIGINT   NOT NULL                COMMENT '图书ID',
    reader_id   BIGINT   NOT NULL                COMMENT '读者ID',
    borrow_time DATETIME NOT NULL                COMMENT '借出时间',
    due_time    DATETIME NOT NULL                COMMENT '应还时间',
    return_time DATETIME                         COMMENT '实际归还时间',
    status      VARCHAR(20) NOT NULL DEFAULT 'BORROWED' COMMENT 'BORROWED|RETURNED|OVERDUE',
    gmt_create  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    gmt_modified DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_reader_status (reader_id, status),
    KEY idx_book_id (book_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='借阅记录';

CREATE TABLE IF NOT EXISTS freeze_audit_log (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    reader_id   BIGINT   NOT NULL                COMMENT '读者ID',
    reason      VARCHAR(200)                     COMMENT '冻结原因',
    overdue_count INT                            COMMENT '超期数量',
    gmt_create  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_reader_id (reader_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='冻结审计日志';

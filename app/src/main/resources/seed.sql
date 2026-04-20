-- mini-library seed data · 与 CASESPEC §8 完全一致
-- bookId: 1001/1002/1003  readerId: 2001(ACTIVE)/2002(FROZEN)

INSERT INTO book (id, isbn, title, author, total_copies, available_copies, status)
VALUES
  (1001, '9787111213826', '深入理解Java虚拟机', '周志明',           3, 3, 'ON_SHELF'),
  (1002, '9787121362729', '代码整洁之道',        'Robert C. Martin', 2, 1, 'ON_SHELF'),
  (1003, '9787115428028', 'Effective Java',      'Joshua Bloch',     1, 0, 'OFF_SHELF')
ON DUPLICATE KEY UPDATE title = VALUES(title);

INSERT INTO reader (id, card_no, name, status)
VALUES
  (2001, 'R0001', '张三', 'ACTIVE'),
  (2002, 'R0002', '李四', 'FROZEN')
ON DUPLICATE KEY UPDATE name = VALUES(name);

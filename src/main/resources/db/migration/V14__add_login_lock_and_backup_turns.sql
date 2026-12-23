ALTER TABLE members
    ADD COLUMN login_fail_count   TINYINT  NOT NULL DEFAULT 0 AFTER password,
    ADD COLUMN login_locked_until DATETIME NULL AFTER login_fail_count;

ALTER TABLE learning_sessions
    ADD COLUMN backup_turns JSON NULL COMMENT 'AI 서버에 닿지 않을 때 이어 갈 같은 주제의 2~4턴';

-- members.role은 계정 종류(보호자/관리자)다. JWT 권한(Role)과 이름이 겹치지 않게 account_type으로 바꾼다.

ALTER TABLE members
    CHANGE COLUMN role account_type ENUM ('GUARDIAN', 'ADMIN') NOT NULL DEFAULT 'GUARDIAN' COMMENT '계정 종류';

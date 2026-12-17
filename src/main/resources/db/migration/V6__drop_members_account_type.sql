-- members.account_type은 저장만 하고 쓰는 곳이 없어 삭제한다. 관리자 기능이 생기면 그때 다시 추가한다.

ALTER TABLE members
    DROP COLUMN account_type;

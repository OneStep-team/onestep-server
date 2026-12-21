-- 상담사 HIL(Human-in-the-Loop) 검토·수정 상태 및 기간별 종합 경과 리포트 검토 테이블 추가.

ALTER TABLE guardian_reports
    ADD COLUMN review_status    ENUM ('DRAFT', 'APPROVED') NOT NULL DEFAULT 'DRAFT' COMMENT '상담사 검토 상태',
    ADD COLUMN counselor_review JSON                       NULL COMMENT '상담사 수정본 및 보호자 반영 설정',
    ADD COLUMN reviewer_name    VARCHAR(60)                NULL COMMENT '검토 담당 상담사',
    ADD COLUMN reviewed_at      DATETIME                   NULL COMMENT '검토 확정 시각';

CREATE TABLE guardian_overall_reviews (
    child_id      BIGINT                     NOT NULL,
    period_key    VARCHAR(10)                NOT NULL COMMENT '1W | 4W',
    review_status ENUM ('DRAFT', 'APPROVED') NOT NULL DEFAULT 'DRAFT',
    assessment    TEXT                       NULL COMMENT '종합 임상 소견 (A)',
    plan          TEXT                       NULL COMMENT '향후 중재 목표 및 권고 (P)',
    org_name      VARCHAR(100)               NULL,
    reviewer_name VARCHAR(60)                NULL,
    reviewed_at   DATETIME                   NULL,
    updated_at    DATETIME                   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_guardian_overall_reviews PRIMARY KEY (child_id, period_key),
    CONSTRAINT fk_guardian_overall_reviews_child FOREIGN KEY (child_id) REFERENCES child_profiles (child_id)
) COMMENT '기간별 종합 경과 리포트 상담사 검토';

-- 리포트는 AI가 준 detail만 보여주므로 metrics를 삭제한다.

ALTER TABLE guardian_reports
    DROP COLUMN metrics;

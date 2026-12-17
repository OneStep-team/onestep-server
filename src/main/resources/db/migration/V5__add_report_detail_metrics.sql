-- AI 리포트의 SOAP 분석·가정 미션 2건(detail)과 차트용 지표(metrics)를 그대로 저장한다.

ALTER TABLE guardian_reports
    ADD COLUMN detail  JSON NULL COMMENT 'AI 분석 (GrowthReportDetail)' AFTER home_mission,
    ADD COLUMN metrics JSON NULL COMMENT '차트용 지표 (ClinicalMetricsSummary)' AFTER detail;

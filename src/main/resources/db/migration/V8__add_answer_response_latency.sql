-- 아동이 선택지를 고르는 데 걸린 시간을 저장해 리포트 생성에 쓴다.

ALTER TABLE chat_answers
    ADD COLUMN response_latency_ms INT NULL COMMENT '답변 반응 시간(ms)' AFTER is_blocked;

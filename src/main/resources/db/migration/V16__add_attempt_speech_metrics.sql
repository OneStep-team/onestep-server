-- 리포트가 말을 시작하기까지 걸린 시간과 작은 목소리를 실제 측정값으로 쓰도록 저장한다. 예전 기록은 NULL(측정 안 함)로 남는다.
ALTER TABLE video_letter_attempts
    ADD COLUMN speech_start_latency_ms INT NULL AFTER speech_text,
    ADD COLUMN is_low_volume BOOLEAN NULL AFTER speech_start_latency_ms;

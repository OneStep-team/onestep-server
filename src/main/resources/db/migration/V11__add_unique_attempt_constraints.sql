-- 동시 제출로 같은 시도 번호가 중복 저장되는 것을 막는다.

ALTER TABLE chat_answers
    ADD CONSTRAINT uk_chat_answers_turn_attempt UNIQUE (turn_id, attempt_no);

ALTER TABLE video_letter_attempts
    ADD CONSTRAINT uk_video_letter_attempts_session_attempt UNIQUE (session_id, attempt_no);

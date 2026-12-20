-- 무응답과 얼굴 미인식은 기회에서 빼므로 한 세션의 시도 기록 수에 상한이 없다.

ALTER TABLE video_letter_attempts
    MODIFY COLUMN attempt_no INT NOT NULL COMMENT '세션 안 전체 시도 순번 (무응답, 얼굴 미인식 포함)';

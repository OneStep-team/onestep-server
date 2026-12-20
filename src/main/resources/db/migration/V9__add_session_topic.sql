-- AI가 만든 주제는 practice_topics에 저장하지 않으므로, 세션이 장소와 주제 내용을 직접 가진다.

ALTER TABLE learning_sessions
    MODIFY COLUMN topic_id BIGINT NULL COMMENT 'NULL이면 AI가 만든 주제',
    ADD COLUMN place_id        BIGINT       NULL AFTER child_id,
    ADD COLUMN topic_title     VARCHAR(100) NULL COMMENT '시작 처리 중이면 NULL' AFTER topic_id,
    ADD COLUMN topic_situation TEXT         NULL AFTER topic_title,
    ADD COLUMN npc_emotion     ENUM ('HAPPY', 'SAD', 'ANGRY', 'SURPRISED', 'NEUTRAL') NULL COMMENT '영상편지 목표 표정' AFTER topic_situation,
    ADD COLUMN target_skill    VARCHAR(100) NULL AFTER npc_emotion;

UPDATE learning_sessions s
    JOIN practice_topics t ON t.topic_id = s.topic_id
SET s.place_id        = t.place_id,
    s.topic_title     = t.title,
    s.topic_situation = t.situation,
    s.npc_emotion     = t.npc_emotion,
    s.target_skill    = t.target_skill;

ALTER TABLE learning_sessions
    MODIFY COLUMN place_id BIGINT NOT NULL,
    ADD CONSTRAINT fk_learning_sessions_place FOREIGN KEY (place_id) REFERENCES places (place_id);

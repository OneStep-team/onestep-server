-- 한걸음 DB 스키마 (ERD v5)

SET NAMES utf8mb4;

CREATE TABLE members (
    member_id        BIGINT        NOT NULL AUTO_INCREMENT,
    email            VARCHAR(100)  NOT NULL COMMENT '로그인 아이디',
    password         VARCHAR(255)  NOT NULL COMMENT 'BCrypt 해시',
    name             VARCHAR(50)   NOT NULL,
    phone            VARCHAR(20)   NULL,
    pin              VARCHAR(255)  NOT NULL COMMENT '보호자 화면 PIN 해시',
    pin_fail_count   TINYINT       NOT NULL DEFAULT 0,
    pin_locked_until DATETIME      NULL,
    region_name      VARCHAR(100)  NULL COMMENT '날씨용 동네 이름',
    region_lat       DECIMAL(9, 6) NULL,
    region_lon       DECIMAL(9, 6) NULL,
    provider         VARCHAR(20)   NULL COMMENT '소셜 로그인 제공자 (보류)',
    provider_id      VARCHAR(100)  NULL COMMENT '소셜 계정 고유 ID (보류)',
    role             ENUM ('GUARDIAN', 'ADMIN') NOT NULL DEFAULT 'GUARDIAN',
    agreed_at        DATETIME      NOT NULL COMMENT '아동 정보 수집 동의 시각',
    created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at       DATETIME      NULL COMMENT '탈퇴 시각',
    CONSTRAINT pk_members PRIMARY KEY (member_id),
    CONSTRAINT uk_members_email UNIQUE (email)
) COMMENT '보호자 계정';

CREATE TABLE child_profiles (
    child_id   BIGINT       NOT NULL AUTO_INCREMENT,
    member_id  BIGINT       NOT NULL,
    nickname   VARCHAR(50)  NOT NULL,
    birth_date DATE         NOT NULL,
    comm_level TINYINT      NOT NULL COMMENT '의사소통 수준 1~3',
    interests  VARCHAR(255) NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at DATETIME     NULL,
    CONSTRAINT pk_child_profiles PRIMARY KEY (child_id),
    CONSTRAINT fk_child_profiles_member FOREIGN KEY (member_id) REFERENCES members (member_id)
) COMMENT '아동 프로필';

CREATE TABLE npcs (
    npc_id      BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(50)  NOT NULL,
    personality TEXT         NOT NULL COMMENT 'AI 프롬프트용 성격 설명',
    model_key   VARCHAR(100) NOT NULL COMMENT '프론트 3D 모델 식별자',
    CONSTRAINT pk_npcs PRIMARY KEY (npc_id)
) COMMENT '마을 NPC';

CREATE TABLE places (
    place_id        BIGINT       NOT NULL AUTO_INCREMENT,
    npc_id          BIGINT       NULL,
    code            VARCHAR(30)  NOT NULL COMMENT '3D 오브젝트 매칭용',
    name            VARCHAR(50)  NOT NULL,
    description     VARCHAR(255) NULL,
    default_content JSON         NULL COMMENT 'AI 실패 시 쓰는 기본 콘텐츠',
    CONSTRAINT pk_places PRIMARY KEY (place_id),
    CONSTRAINT uk_places_code UNIQUE (code),
    CONSTRAINT fk_places_npc FOREIGN KEY (npc_id) REFERENCES npcs (npc_id)
) COMMENT '마을 장소';

CREATE TABLE practice_topics (
    topic_id     BIGINT       NOT NULL AUTO_INCREMENT,
    member_id    BIGINT       NULL COMMENT 'NULL이면 기본 연습 주제',
    place_id     BIGINT       NOT NULL,
    title        VARCHAR(100) NOT NULL,
    npc_emotion  ENUM ('HAPPY', 'SAD', 'ANGRY', 'SURPRISED', 'NEUTRAL') NOT NULL COMMENT '영상편지 목표 표정',
    situation    TEXT         NULL,
    target_skill VARCHAR(100) NOT NULL,
    difficulty   TINYINT      NULL,
    is_default   BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at   DATETIME     NULL,
    CONSTRAINT pk_practice_topics PRIMARY KEY (topic_id),
    CONSTRAINT fk_practice_topics_member FOREIGN KEY (member_id) REFERENCES members (member_id),
    CONSTRAINT fk_practice_topics_place FOREIGN KEY (place_id) REFERENCES places (place_id)
) COMMENT '연습 주제';

CREATE TABLE learning_sessions (
    session_id     BIGINT   NOT NULL AUTO_INCREMENT,
    child_id       BIGINT   NOT NULL,
    topic_id       BIGINT   NOT NULL,
    status         ENUM ('CHAT', 'READY', 'CALL', 'DONE') NOT NULL DEFAULT 'CHAT',
    closing_choice ENUM ('VIDEO_LETTER', 'QUIT') NULL,
    is_fallback    BOOLEAN  NOT NULL DEFAULT FALSE COMMENT 'AI 대신 기본 콘텐츠 사용 여부',
    started_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at       DATETIME NULL,
    CONSTRAINT pk_learning_sessions PRIMARY KEY (session_id),
    CONSTRAINT fk_learning_sessions_child FOREIGN KEY (child_id) REFERENCES child_profiles (child_id),
    CONSTRAINT fk_learning_sessions_topic FOREIGN KEY (topic_id) REFERENCES practice_topics (topic_id)
) COMMENT '학습 세션';

CREATE TABLE chat_turns (
    turn_id    BIGINT   NOT NULL AUTO_INCREMENT,
    session_id BIGINT   NOT NULL,
    turn_no    TINYINT  NOT NULL COMMENT '1~4',
    turn_role  ENUM ('EMOTION', 'SITUATION', 'REACTION', 'CLOSING') NOT NULL,
    npc_line   TEXT     NOT NULL,
    choices    JSON     NOT NULL COMMENT '선택지 2~3개 (글, 이모지, 정답 여부)',
    hint       TEXT     NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_chat_turns PRIMARY KEY (turn_id),
    CONSTRAINT uk_chat_turns_session_turn UNIQUE (session_id, turn_no),
    CONSTRAINT fk_chat_turns_session FOREIGN KEY (session_id) REFERENCES learning_sessions (session_id)
) COMMENT '짧은 대화 NPC 턴';

CREATE TABLE chat_answers (
    answer_id   BIGINT       NOT NULL AUTO_INCREMENT,
    turn_id     BIGINT       NOT NULL,
    attempt_no  TINYINT      NOT NULL,
    answer_text VARCHAR(255) NOT NULL,
    is_correct  BOOLEAN      NULL COMMENT '4턴(마무리)은 NULL',
    is_unknown  BOOLEAN      NOT NULL DEFAULT FALSE COMMENT '잘 모르겠어 선택 여부',
    is_blocked  BOOLEAN      NOT NULL DEFAULT FALSE COMMENT '위험 발화로 막힘',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_chat_answers PRIMARY KEY (answer_id),
    CONSTRAINT fk_chat_answers_turn FOREIGN KEY (turn_id) REFERENCES chat_turns (turn_id)
) COMMENT '짧은 대화 아동 선택';

CREATE TABLE video_letter_attempts (
    attempt_id        BIGINT        NOT NULL AUTO_INCREMENT,
    session_id        BIGINT        NOT NULL,
    attempt_no        TINYINT       NOT NULL COMMENT '1~3',
    is_guided         BOOLEAN       NOT NULL DEFAULT FALSE COMMENT '모범 답안을 보고 한 시도',
    target_emotion    ENUM ('HAPPY', 'SAD', 'ANGRY', 'SURPRISED', 'NEUTRAL') NOT NULL,
    detected_emotion  ENUM ('HAPPY', 'SAD', 'ANGRY', 'SURPRISED', 'NEUTRAL') NULL,
    confidence        DECIMAL(4, 3) NULL,
    eye_contact_ratio DECIMAL(5, 2) NULL COMMENT '0~100',
    speech_text       TEXT          NULL,
    is_expression_ok  BOOLEAN       NULL,
    is_speech_ok      BOOLEAN       NULL,
    is_success        BOOLEAN       NOT NULL,
    exception_type    ENUM ('NO_FACE', 'NO_RESPONSE') NULL,
    is_blocked        BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_video_letter_attempts PRIMARY KEY (attempt_id),
    CONSTRAINT fk_video_letter_attempts_session FOREIGN KEY (session_id) REFERENCES learning_sessions (session_id)
) COMMENT '영상편지 시도';

CREATE TABLE guardian_reports (
    report_id    BIGINT   NOT NULL AUTO_INCREMENT,
    session_id   BIGINT   NOT NULL,
    status       ENUM ('GENERATING', 'DONE', 'FAILED') NOT NULL DEFAULT 'GENERATING',
    summary      TEXT     NULL,
    home_mission TEXT     NULL,
    created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_guardian_reports PRIMARY KEY (report_id),
    CONSTRAINT uk_guardian_reports_session UNIQUE (session_id),
    CONSTRAINT fk_guardian_reports_session FOREIGN KEY (session_id) REFERENCES learning_sessions (session_id)
) COMMENT 'AI 성장 리포트';

CREATE TABLE guardian_alerts (
    alert_id   BIGINT   NOT NULL AUTO_INCREMENT,
    session_id BIGINT   NOT NULL,
    source     ENUM ('SHORT_CHAT', 'VIDEO_LETTER') NOT NULL,
    category   ENUM ('SELF_HARM', 'VIOLENCE', 'ANXIETY') NOT NULL,
    is_checked BOOLEAN  NOT NULL DEFAULT FALSE,
    checked_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_guardian_alerts PRIMARY KEY (alert_id),
    CONSTRAINT fk_guardian_alerts_session FOREIGN KEY (session_id) REFERENCES learning_sessions (session_id)
) COMMENT '위험 발화 보호자 알림';

CREATE TABLE rag_documents (
    doc_id       BIGINT       NOT NULL AUTO_INCREMENT,
    place_id     BIGINT       NULL COMMENT 'NULL이면 모든 장소 공통',
    target_skill VARCHAR(100) NULL,
    title        VARCHAR(200) NOT NULL,
    content      TEXT         NOT NULL,
    source       VARCHAR(255) NULL,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_rag_documents PRIMARY KEY (doc_id),
    CONSTRAINT fk_rag_documents_place FOREIGN KEY (place_id) REFERENCES places (place_id)
) COMMENT '경량 RAG 자료';

CREATE TABLE child_learning_profiles (
    child_id                 BIGINT       NOT NULL,
    completed_session_count  INT          NOT NULL DEFAULT 0,
    recent_topic_ids         JSON         NULL,
    recent_episode_summaries JSON         NULL,
    emotion_stats            JSON         NULL,
    confused_emotion_pairs   JSON         NULL,
    weak_turn_role           ENUM ('EMOTION', 'SITUATION', 'REACTION') NULL,
    recent_closing_choices   JSON         NULL,
    last_home_mission        VARCHAR(255) NULL,
    updated_at               DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_child_learning_profiles PRIMARY KEY (child_id),
    CONSTRAINT fk_child_learning_profiles_child FOREIGN KEY (child_id) REFERENCES child_profiles (child_id)
) COMMENT 'AI 서버 전용 아동 학습 요약';

CREATE INDEX idx_practice_topics_place ON practice_topics (place_id, deleted_at);
CREATE INDEX idx_learning_sessions_child ON learning_sessions (child_id, started_at);
CREATE INDEX idx_guardian_alerts_session_checked ON guardian_alerts (session_id, is_checked);
CREATE INDEX idx_rag_documents_place_skill ON rag_documents (place_id, target_skill);

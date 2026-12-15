-- 로컬 테스트 계정 (local에서만 사용)
-- test@onestep.com / test1234 / PIN 1234

SET NAMES utf8mb4;

INSERT INTO members (member_id, email, password, name, phone, pin, region_name, region_lat, region_lon, role, agreed_at)
VALUES (1, 'test@onestep.com', '$2a$10$ugqBshT7EcDxbQ50SfeqjuNfprclybm5j4M0kQky.pusP5LDPFJCu', '김보호', '010-1234-5678',
        '$2a$10$8LgrUM/fr0LCGNmqXLrIA.2XpljnOZQXlWxmX9nJW7CWyeti7Rczy', '구미시 진평동', 36.107000, 128.418000,
        'GUARDIAN', NOW());

INSERT INTO child_profiles (child_id, member_id, nickname, birth_date, comm_level, interests)
VALUES (1, 1, '하늘', '2018-05-03', 2, '공룡, 기차');

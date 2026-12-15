-- 로컬 테스트 계정 (local 프로필에서만 실행, Flyway afterMigrate 콜백)
-- test@onestep.com / test1234 / PIN 1234
-- 마이그레이션이 끝날 때마다 실행되므로 INSERT IGNORE로 여러 번 실행해도 안전하게 둔다.

SET NAMES utf8mb4;

INSERT IGNORE INTO members (member_id, email, password, name, phone, pin, region_name, region_lat, region_lon, account_type, agreed_at)
VALUES (1, 'test@onestep.com', '$2a$10$ugqBshT7EcDxbQ50SfeqjuNfprclybm5j4M0kQky.pusP5LDPFJCu', '김보호', '010-1234-5678',
        '$2a$10$8LgrUM/fr0LCGNmqXLrIA.2XpljnOZQXlWxmX9nJW7CWyeti7Rczy', '구미시 진평동', 36.107000, 128.418000,
        'GUARDIAN', NOW());

INSERT IGNORE INTO child_profiles (child_id, member_id, nickname, birth_date, comm_level, interests)
VALUES (1, 1, '하늘', '2018-05-03', 2, '공룡, 기차');

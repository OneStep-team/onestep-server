-- 예전 탈퇴는 숨기기만 해서 정보가 남아 있었다. 지금의 탈퇴(MemberService.withdraw)와 똑같이 모두 지운다. 되돌릴 수 없다.
DELETE FROM guardian_alerts WHERE session_id IN
    (SELECT session_id FROM learning_sessions WHERE child_id IN
        (SELECT c.child_id FROM child_profiles c JOIN members m ON m.member_id = c.member_id WHERE m.deleted_at IS NOT NULL));
DELETE FROM guardian_reports WHERE session_id IN
    (SELECT session_id FROM learning_sessions WHERE child_id IN
        (SELECT c.child_id FROM child_profiles c JOIN members m ON m.member_id = c.member_id WHERE m.deleted_at IS NOT NULL));
DELETE FROM video_letter_attempts WHERE session_id IN
    (SELECT session_id FROM learning_sessions WHERE child_id IN
        (SELECT c.child_id FROM child_profiles c JOIN members m ON m.member_id = c.member_id WHERE m.deleted_at IS NOT NULL));
DELETE FROM chat_answers WHERE turn_id IN (SELECT turn_id FROM chat_turns WHERE session_id IN
    (SELECT session_id FROM learning_sessions WHERE child_id IN
        (SELECT c.child_id FROM child_profiles c JOIN members m ON m.member_id = c.member_id WHERE m.deleted_at IS NOT NULL)));
DELETE FROM chat_turns WHERE session_id IN
    (SELECT session_id FROM learning_sessions WHERE child_id IN
        (SELECT c.child_id FROM child_profiles c JOIN members m ON m.member_id = c.member_id WHERE m.deleted_at IS NOT NULL));
DELETE FROM learning_sessions WHERE child_id IN
    (SELECT c.child_id FROM child_profiles c JOIN members m ON m.member_id = c.member_id WHERE m.deleted_at IS NOT NULL);
DELETE FROM child_learning_profiles WHERE child_id IN
    (SELECT c.child_id FROM child_profiles c JOIN members m ON m.member_id = c.member_id WHERE m.deleted_at IS NOT NULL);
DELETE FROM guardian_overall_reviews WHERE child_id IN
    (SELECT c.child_id FROM child_profiles c JOIN members m ON m.member_id = c.member_id WHERE m.deleted_at IS NOT NULL);
DELETE FROM child_profiles WHERE member_id IN (SELECT member_id FROM members WHERE deleted_at IS NOT NULL);
DELETE FROM practice_topics WHERE member_id IN (SELECT member_id FROM members WHERE deleted_at IS NOT NULL);
DELETE FROM members WHERE deleted_at IS NOT NULL;

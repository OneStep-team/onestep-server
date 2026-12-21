-- 1차 오답 반응(no.r)이 정답 표정을 직접 알려주지 않도록 부드러운 말 힌트로 완화한다.

UPDATE places
SET default_content = JSON_SET(
    default_content,
    '$.turns[0].choices[1].npcReaction',
    '나는 울고 있지 않아~ 내 눈이랑 입 모양을 한 번 더 자세히 살펴볼래?'
)
WHERE place_id = 1;

UPDATE places
SET default_content = JSON_SET(
    default_content,
    '$.turns[0].choices[1].npcReaction',
    '나 화난 거 아니야~ 내 표정이 어떤지 눈이랑 입을 다시 한번 살펴볼래?'
)
WHERE place_id = 2;

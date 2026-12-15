-- 한걸음 기준 데이터 (모든 환경)

SET NAMES utf8mb4;

INSERT INTO npcs (npc_id, name, personality, model_key)
VALUES (1, '민수', '놀이터에서 공놀이를 좋아하는 활발한 8살 친구. 말이 빠르고 감정이 얼굴에 잘 드러난다.', 'npc_minsu'),
       (2, '지유', '빵집에 자주 오는 밝고 수다스러운 8살 친구. 친구에게 다정하게 말한다.', 'npc_jiyu');

INSERT INTO places (place_id, npc_id, code, name, description, default_content)
VALUES (1, 1, 'PLAYGROUND', '놀이터', '그네와 미끄럼틀이 있는 마을 놀이터',
        '{
          "turns": [
            {
              "turnRole": "EMOTION",
              "npcLine": "어... 내 공이 터져 버렸어. 내 기분이 어때 보여?",
              "choices": [
                {"text": "슬퍼 보여", "emoji": "😢", "isCorrect": true},
                {"text": "신나 보여", "emoji": "😆", "isCorrect": false}
              ],
              "hint": "내 얼굴을 봐. 눈썹이 축 처져 있지?"
            },
            {
              "turnRole": "SITUATION",
              "npcLine": "왜 이런 기분인지 알 것 같아?",
              "choices": [
                {"text": "공이 터져서", "emoji": "⚽", "isCorrect": true},
                {"text": "배가 고파서", "emoji": "🍔", "isCorrect": false}
              ],
              "hint": "내 공이 어떻게 됐다고 했지?"
            },
            {
              "turnRole": "REACTION",
              "npcLine": "나한테 뭐라고 말해 줄래?",
              "choices": [
                {"text": "속상하겠다", "emoji": "🤗", "isCorrect": true},
                {"text": "그게 뭐 어때", "emoji": "🙄", "isCorrect": false}
              ],
              "hint": "슬플 때 들으면 힘이 나는 말은 뭘까?"
            },
            {
              "turnRole": "CLOSING",
              "npcLine": "고마워! 나한테 영상편지 보내 줄래?",
              "choices": [
                {"text": "영상편지 보내기", "emoji": "💌", "isCorrect": null},
                {"text": "다음에 할래", "emoji": "👋", "isCorrect": null}
              ],
              "hint": null
            }
          ]
        }'),
       (2, 2, 'BAKERY', '빵집', '케이크와 빵을 파는 마을 빵집',
        '{
          "turns": [
            {
              "turnRole": "EMOTION",
              "npcLine": "안녕! 오늘 나 기분 좋은 일 있어! 내 기분이 어때 보여?",
              "choices": [
                {"text": "기뻐 보여", "emoji": "😊", "isCorrect": true},
                {"text": "슬퍼 보여", "emoji": "😢", "isCorrect": false}
              ],
              "hint": "내 얼굴을 봐! 웃고 있지?"
            },
            {
              "turnRole": "SITUATION",
              "npcLine": "오늘 내 생일이라 케이크를 사러 왔어. 내가 왜 기분이 좋을까?",
              "choices": [
                {"text": "생일이라서", "emoji": "🎂", "isCorrect": true},
                {"text": "비가 와서", "emoji": "🌧️", "isCorrect": false}
              ],
              "hint": "오늘이 무슨 날이라고 했지?"
            },
            {
              "turnRole": "REACTION",
              "npcLine": "나한테 뭐라고 말해 줄래?",
              "choices": [
                {"text": "생일 축하해", "emoji": "🎉", "isCorrect": true},
                {"text": "나 갈래", "emoji": "🚶", "isCorrect": false}
              ],
              "hint": "생일인 친구에게 하는 말은 뭘까?"
            },
            {
              "turnRole": "CLOSING",
              "npcLine": "고마워! 나한테 영상편지 보내 줄래?",
              "choices": [
                {"text": "영상편지 보내기", "emoji": "💌", "isCorrect": null},
                {"text": "다음에 할래", "emoji": "👋", "isCorrect": null}
              ],
              "hint": null
            }
          ]
        }');

INSERT INTO practice_topics (topic_id, member_id, place_id, title, npc_emotion, situation, target_skill, difficulty, is_default)
VALUES (1, NULL, 2, '케이크 고르기', 'HAPPY', '오늘 지유 생일이라 케이크를 사러 왔다', '축하하기', 1, TRUE),
       (2, NULL, 2, '좋아하는 빵이 다 팔렸어요', 'SAD', '지유가 좋아하는 소시지빵이 다 팔려서 아쉬워한다', '위로하기', 2, TRUE),
       (3, NULL, 1, '공이 터졌어요', 'SAD', '민수가 아끼던 공이 놀다가 터져 버렸다', '위로하기', 1, TRUE),
       (4, NULL, 1, '새치기를 당했어요', 'ANGRY', '민수가 미끄럼틀 줄을 서 있는데 다른 아이가 새치기를 했다', '공감하기', 2, TRUE);

INSERT INTO rag_documents (place_id, target_skill, title, content, source)
VALUES (NULL, NULL, '표정으로 기분 읽기',
        '기쁠 때는 입꼬리가 올라가고 눈이 가늘어진다. 슬플 때는 눈썹 안쪽이 올라가고 입꼬리가 내려간다. 화날 때는 눈썹이 모이고 입을 꽉 다문다. 질문은 "기분이 어때 보여?"처럼 짧게 하고 선택지는 그림과 함께 2~3개로 준다.',
        '[TODO] 출처 확정 전 임시 자료'),
       (NULL, '위로하기', '슬픈 친구 위로하기',
        '친구가 슬퍼 보이면 먼저 "속상하겠다"처럼 마음을 알아주는 말을 한다. 이유를 묻고, 도와줄 수 있는 일을 짧게 제안한다. 친구의 기분을 고치려고 서두르지 않는다.',
        '[TODO] 출처 확정 전 임시 자료'),
       (2, '축하하기', '축하하는 말 하기',
        '좋은 일이 생긴 친구에게는 웃는 얼굴로 눈을 보며 "축하해"라고 말한다. 무엇을 축하하는지 함께 말하면 더 좋다. 예: "생일 축하해!"',
        '[TODO] 출처 확정 전 임시 자료'),
       (1, '공감하기', '화난 친구에게 공감하기',
        '친구가 화나 보이면 "화났구나"처럼 감정을 말로 짚어 준다. 왜 화가 났는지 들어 주고, 같이 화내거나 상대를 탓하지 않는다. 차분한 목소리로 짧게 말한다.',
        '[TODO] 출처 확정 전 임시 자료');

package com.onestep.server.domain.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.onestep.server.domain.report.service.ReportGenerator;
import com.onestep.server.domain.report.service.ReportRecovery;
import com.onestep.server.infra.ai.AiCallException;
import com.onestep.server.infra.ai.AiClient;
import com.onestep.server.infra.ai.dto.AiReport;
import com.onestep.server.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class ReportGenerateTest extends IntegrationTest {

	@MockitoBean
	private AiClient aiClient;

	@Autowired
	private ReportGenerator reportGenerator;

	@Autowired
	private ReportRecovery reportRecovery;

	private Long memberId;
	private Long childId;
	private Long sessionId;

	@BeforeEach
	void setUp() {
		memberId = testData.insertMember("generate@onestep.com");
		childId = testData.insertChild(memberId);
		sessionId = testData.insertSession(childId, 6L);
	}

	@Test
	@DisplayName("AI 리포트를 받으면 summary, detail을 저장하고 학습 요약을 갱신한다")
	void generate() {
		Long reportId = testData.insertReport(sessionId, "GENERATING");
		given(aiClient.generateReport(any())).willReturn(new AiReport.Response(sessionId, "DONE",
				"기쁨 감정을 잘 읽었어요.", "가족과 웃는 표정 연습하기", Map.of("sessionOverview", "생일 케이크 세션"),
				new AiReport.LearningProfile(1, List.of(6), List.of("생일 케이크"), Map.of(), List.of(), "EMOTION",
						List.of("VIDEO_LETTER"), "가족과 웃는 표정 연습하기"),
				false, false));

		reportGenerator.generate(sessionId);

		assertThat(reportColumn(reportId, "status")).isEqualTo("DONE");
		assertThat(reportColumn(reportId, "summary")).isEqualTo("기쁨 감정을 잘 읽었어요.");
		assertThat(reportColumn(reportId, "detail")).contains("생일 케이크 세션");
		Integer completed = testData.jdbc().sql(
						"SELECT completed_session_count FROM child_learning_profiles WHERE child_id = :id")
				.param("id", childId).query(Integer.class).single();
		assertThat(completed).isEqualTo(1);
	}

	@Test
	@DisplayName("약한 턴이 없는(weakTurnRole null) 학습 요약도 저장하고 리포트를 DONE으로 둔다")
	void generateWithoutWeakTurnRole() {
		Long reportId = testData.insertReport(sessionId, "GENERATING");
		given(aiClient.generateReport(any())).willReturn(new AiReport.Response(sessionId, "DONE",
				"놀람 감정을 잘 읽었어요.", "놀란 표정 따라 하기", Map.of("sessionOverview", "무당벌레 세션"),
				new AiReport.LearningProfile(1, List.of(6), List.of("무당벌레"), Map.of(), Map.of(), null,
						List.of("VIDEO_LETTER"), "놀란 표정 따라 하기"),
				false, false));

		reportGenerator.generate(sessionId);

		assertThat(reportColumn(reportId, "status")).isEqualTo("DONE");
		String weakTurnRole = testData.jdbc().sql(
						"SELECT weak_turn_role FROM child_learning_profiles WHERE child_id = :id")
				.param("id", childId).query(String.class).optional().orElse(null);
		assertThat(weakTurnRole).isNull();
	}

	@Test
	@DisplayName("답변 반응 시간과 3번째 시도부터의 정답 강조를 AI에 보낸다")
	void sendAnswerMetrics() {
		testData.insertReport(sessionId, "GENERATING");
		testData.jdbc().sql("""
						INSERT INTO chat_turns (session_id, turn_no, turn_role, npc_line, choices)
						VALUES (:id, 1, 'EMOTION', '어떤 기분일까?', '[]')
						""")
				.param("id", sessionId).update();
		for (int attemptNo = 1; attemptNo <= 3; attemptNo++) {
			testData.jdbc().sql("""
							INSERT INTO chat_answers (turn_id, attempt_no, answer_text, is_correct, response_latency_ms)
							SELECT turn_id, :attemptNo, '답', :correct, :latency FROM chat_turns WHERE session_id = :id
							""")
					.param("attemptNo", attemptNo)
					.param("correct", attemptNo == 3)
					.param("latency", attemptNo * 1000)
					.param("id", sessionId)
					.update();
		}
		given(aiClient.generateReport(any())).willThrow(new AiCallException());

		reportGenerator.generate(sessionId);

		ArgumentCaptor<AiReport.Request> captor = ArgumentCaptor.forClass(AiReport.Request.class);
		then(aiClient).should().generateReport(captor.capture());
		List<AiReport.ChatAnswer> answers = captor.getValue().chatTurns().getFirst().answers();
		assertThat(answers).extracting(AiReport.ChatAnswer::highlightShown).containsExactly(false, false, true);
		assertThat(answers).extracting(AiReport.ChatAnswer::responseLatencyMs).containsExactly(1000, 2000, 3000);
	}

	@Test
	@DisplayName("DB에 저장된 영상편지 시도 기록을 AI 리포트 요청에 담아 보낸다")
	void sendVideoLetterAttempts() {
		testData.insertReport(sessionId, "GENERATING");
		testData.jdbc().sql("""
						INSERT INTO video_letter_attempts (session_id, attempt_no, is_guided, target_emotion,
						    detected_emotion, confidence, eye_contact_ratio, speech_text, speech_start_latency_ms, is_low_volume,
						    is_expression_ok, is_speech_ok, is_success, is_blocked)
						VALUES (:id, 1, FALSE, 'HAPPY', 'HAPPY', 0.850, 72.50, '생일 축하해', 1200, FALSE,
						    TRUE, TRUE, TRUE, FALSE)
						""")
				.param("id", sessionId).update();
		given(aiClient.generateReport(any())).willThrow(new AiCallException());

		reportGenerator.generate(sessionId);

		ArgumentCaptor<AiReport.Request> captor = ArgumentCaptor.forClass(AiReport.Request.class);
		then(aiClient).should().generateReport(captor.capture());
		List<AiReport.VideoLetterAttempt> attempts = captor.getValue().videoLetterAttempts();
		assertThat(attempts).hasSize(1);
		assertThat(attempts.getFirst().attemptNo()).isEqualTo(1);
		assertThat(attempts.getFirst().speechText()).isEqualTo("생일 축하해");
		assertThat(attempts.getFirst().speechStartLatencyMs()).isEqualTo(1200);
		assertThat(attempts.getFirst().lowVolumeDetected()).isFalse();
		assertThat(attempts.getFirst().isSuccess()).isTrue();
	}

	@Test
	@DisplayName("AI 서버가 실패하면 리포트를 FAILED로 둔다")
	void generateFailed() {
		Long reportId = testData.insertReport(sessionId, "GENERATING");
		given(aiClient.generateReport(any())).willThrow(new AiCallException());

		reportGenerator.generate(sessionId);

		assertThat(reportColumn(reportId, "status")).isEqualTo("FAILED");
	}

	@Test
	@DisplayName("서버가 켜질 때 생성 중으로 남은 리포트는 FAILED로 바꾸고 나머지는 그대로 둔다")
	void recoverInterrupted() {
		Long interruptedId = testData.insertReport(sessionId, "GENERATING");
		Long doneId = testData.insertReport(testData.insertSession(childId, 1L), "DONE");

		reportRecovery.run(null);

		assertThat(reportColumn(interruptedId, "status")).isEqualTo("FAILED");
		assertThat(reportColumn(doneId, "status")).isEqualTo("DONE");
	}

	@Test
	@DisplayName("실패한 리포트는 다시 생성 중 상태로 바꿀 수 있다")
	void regenerate() throws Exception {
		Long reportId = testData.insertReport(sessionId, "FAILED");

		mockMvc.perform(post("/api/reports/{id}/regenerate", reportId)
						.header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isOk());

		assertThat(reportColumn(reportId, "status")).isEqualTo("GENERATING");
	}

	@Test
	@DisplayName("완료된 리포트는 다시 생성할 수 없다")
	void regenerateDone() throws Exception {
		Long reportId = testData.insertReport(sessionId, "DONE");

		mockMvc.perform(post("/api/reports/{id}/regenerate", reportId)
						.header(HttpHeaders.AUTHORIZATION, guardianToken(memberId)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INVALID_STATUS"));
	}

	private String reportColumn(Long reportId, String column) {
		return testData.jdbc().sql("SELECT " + column + " FROM guardian_reports WHERE report_id = :id")
				.param("id", reportId).query(String.class).single();
	}
}

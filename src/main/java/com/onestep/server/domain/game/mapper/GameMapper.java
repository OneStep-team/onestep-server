package com.onestep.server.domain.game.mapper;

import com.onestep.server.domain.game.model.AlertRow;
import com.onestep.server.domain.game.model.AnswerRow;
import com.onestep.server.domain.game.model.CandidateTopic;
import com.onestep.server.domain.game.model.ChatAnswer;
import com.onestep.server.domain.game.model.ChatTurn;
import com.onestep.server.domain.game.model.GamePlace;
import com.onestep.server.domain.game.model.LearningProfileRow;
import com.onestep.server.domain.game.model.LearningSession;
import com.onestep.server.domain.game.model.PlaceContext;
import com.onestep.server.domain.game.model.RagDocumentRow;
import com.onestep.server.domain.game.model.RecentTopic;
import com.onestep.server.domain.game.model.SessionRow;
import com.onestep.server.domain.game.model.SessionTopic;
import com.onestep.server.domain.game.model.VideoLetterAttempt;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface GameMapper {

	List<GamePlace> findPlaces();

	PlaceContext findPlaceContext(Long placeId);

	List<CandidateTopic> findCandidateTopics(@Param("placeId") Long placeId, @Param("memberId") Long memberId);

	List<RagDocumentRow> findRagDocuments(Long placeId);

	LearningProfileRow findLearningProfile(Long childId);

	List<RecentTopic> findRecentTopics(Long childId);

	/** 첫 시도 정답률이 가장 낮은 연습 기술. 모두 맞혔거나 기록이 적으면 null */
	String findWeakestTargetSkill(Long childId);

	void insertSession(LearningSession session);

	void updateSessionStart(@Param("sessionId") Long sessionId, @Param("topic") SessionTopic topic,
			@Param("isFallback") boolean isFallback, @Param("backupTurns") String backupTurns);

	SessionRow findSession(Long sessionId);

	Long lockSession(Long sessionId);

	void insertTurn(ChatTurn turn);

	ChatTurn findTurn(@Param("sessionId") Long sessionId, @Param("turnNo") int turnNo);

	int countAnswers(Long turnId);

	void insertAnswer(ChatAnswer answer);

	void insertAlert(@Param("sessionId") Long sessionId, @Param("source") String source,
			@Param("category") String category);

	void updateSessionStatus(@Param("sessionId") Long sessionId, @Param("status") String status,
			@Param("closingChoice") String closingChoice, @Param("ended") boolean ended);

	/** 하루 넘게 멈춘 영상편지. AI 호출이 몰리지 않게 최근 7일 안의 것을 한 번에 20개까지만 준다. */
	List<Long> findStaleCallIds();

	void updateEndedAtToLastActivity(Long sessionId);

	List<VideoLetterAttempt> findAttempts(Long sessionId);

	void insertAttempt(VideoLetterAttempt attempt);

	List<ChatTurn> findTurns(Long sessionId);

	List<AnswerRow> findAnswers(Long sessionId);

	List<AlertRow> findAlerts(Long sessionId);
}

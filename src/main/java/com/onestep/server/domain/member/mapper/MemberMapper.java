package com.onestep.server.domain.member.mapper;

import com.onestep.server.domain.member.model.Member;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberMapper {

	boolean existsByEmail(String email);

	void insert(Member member);

	Member findActiveByEmailForUpdate(String email);

	Member findActiveById(Long memberId);

	Member findActiveByIdForUpdate(Long memberId);

	void updateInfo(Member member);

	void updatePassword(@Param("memberId") Long memberId, @Param("password") String password);

	void updatePin(@Param("memberId") Long memberId, @Param("pin") String pin);

	void updateLoginStatus(@Param("memberId") Long memberId, @Param("loginFailCount") int loginFailCount,
			@Param("loginLockedUntil") LocalDateTime loginLockedUntil);

	void deleteAlerts(Long memberId);

	void deleteReports(Long memberId);

	void deleteAttempts(Long memberId);

	void deleteAnswers(Long memberId);

	void deleteTurns(Long memberId);

	void deleteSessions(Long memberId);

	void deleteLearningProfiles(Long memberId);

	void deleteOverallReviews(Long memberId);

	void deleteChildren(Long memberId);

	void deleteTopics(Long memberId);

	void deleteMember(Long memberId);

	void updatePinStatus(@Param("memberId") Long memberId, @Param("pinFailCount") int pinFailCount,
			@Param("pinLockedUntil") LocalDateTime pinLockedUntil);
}

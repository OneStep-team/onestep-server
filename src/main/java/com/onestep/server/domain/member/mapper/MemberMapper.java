package com.onestep.server.domain.member.mapper;

import com.onestep.server.domain.member.model.Member;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberMapper {

	boolean existsByEmail(String email);

	void insert(Member member);

	Member findActiveByEmail(String email);

	Member findActiveById(Long memberId);

	Member findActiveByIdForUpdate(Long memberId);

	void updateInfo(Member member);

	void updatePassword(@Param("memberId") Long memberId, @Param("password") String password);

	void updatePin(@Param("memberId") Long memberId, @Param("pin") String pin);

	void softDelete(Long memberId);

	void updatePinStatus(@Param("memberId") Long memberId, @Param("pinFailCount") int pinFailCount,
			@Param("pinLockedUntil") LocalDateTime pinLockedUntil);
}

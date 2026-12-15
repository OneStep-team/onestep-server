package com.onestep.server.domain.member.mapper;

import com.onestep.server.domain.member.model.Member;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MemberMapper {

	boolean existsByEmail(String email);

	void insert(Member member);

	Member findActiveByEmail(String email);

	Member findActiveById(Long memberId);
}

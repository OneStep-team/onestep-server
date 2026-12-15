package com.onestep.server.domain.member.mapper;

import com.onestep.server.domain.member.model.ChildProfile;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChildProfileMapper {

	void insert(ChildProfile childProfile);

	List<ChildProfile> findActiveByMemberId(Long memberId);

	ChildProfile findActiveById(Long childId);

	void update(ChildProfile childProfile);

	void softDeleteByMemberId(Long memberId);
}

package com.onestep.server.domain.member.mapper;

import com.onestep.server.domain.member.model.ChildProfile;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChildProfileMapper {

	void insert(ChildProfile childProfile);
}

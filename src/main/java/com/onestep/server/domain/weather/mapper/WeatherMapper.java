package com.onestep.server.domain.weather.mapper;

import com.onestep.server.domain.weather.model.Region;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface WeatherMapper {

	Region findRegionByMemberId(Long memberId);

	Region findRegionByChildId(Long childId);
}

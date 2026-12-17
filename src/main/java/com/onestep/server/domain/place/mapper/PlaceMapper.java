package com.onestep.server.domain.place.mapper;

import com.onestep.server.domain.place.dto.PlaceOptionResponse;
import com.onestep.server.domain.place.model.Place;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PlaceMapper {

	List<Place> findAll();

	List<PlaceOptionResponse> findAllOptions();

	boolean existsById(Long placeId);

	String findCodeById(Long placeId);
}

package com.onestep.server.domain.place.controller;

import com.onestep.server.domain.place.dto.PlaceOptionResponse;
import com.onestep.server.domain.place.mapper.PlaceMapper;
import com.onestep.server.global.response.ApiResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/places")
@RequiredArgsConstructor
public class PlaceController {

	private final PlaceMapper placeMapper;

	@GetMapping
	public ApiResponse<List<PlaceOptionResponse>> getPlaces() {
		return ApiResponse.ok(placeMapper.findAllOptions());
	}
}

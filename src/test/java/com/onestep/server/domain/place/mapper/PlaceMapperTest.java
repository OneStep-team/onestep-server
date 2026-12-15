package com.onestep.server.domain.place.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.onestep.server.domain.place.model.Place;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;

@MybatisTest
@AutoConfigureTestDatabase(replace = Replace.NONE)
class PlaceMapperTest {

	@Autowired
	private PlaceMapper placeMapper;

	@Test
	@DisplayName("기본 장소 2곳을 조회한다")
	void findAll() {
		List<Place> places = placeMapper.findAll();

		assertThat(places)
				.extracting(Place::getCode, Place::getName, Place::getNpcId)
				.containsExactly(
						tuple("PLAYGROUND", "놀이터", 1L),
						tuple("BAKERY", "빵집", 2L));
	}
}

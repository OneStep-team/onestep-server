package com.onestep.server.support;

import com.onestep.server.global.security.JwtProvider;
import com.onestep.server.global.security.TokenMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public abstract class IntegrationTest {

	@Autowired
	protected MockMvc mockMvc;

	@Autowired
	protected TestDataHelper testData;

	@Autowired
	private JwtProvider jwtProvider;

	protected String loginToken(Long memberId) {
		return "Bearer " + jwtProvider.createToken(memberId, TokenMode.LOGIN);
	}

	protected String guardianToken(Long memberId) {
		return "Bearer " + jwtProvider.createToken(memberId, TokenMode.GUARDIAN);
	}
}

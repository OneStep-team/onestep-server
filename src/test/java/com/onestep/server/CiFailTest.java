package com.onestep.server;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.fail;

class CiFailTest {

	@Test
	void fail_on_purpose() {
		fail("CI 실패 확인용");
	}
}

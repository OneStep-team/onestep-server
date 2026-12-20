package com.onestep.server.domain.report.service;

import com.onestep.server.domain.report.mapper.ReportMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReportRecovery implements ApplicationRunner {

	private final ReportMapper reportMapper;

	@Override
	public void run(ApplicationArguments args) {
		int count = reportMapper.failInterrupted();
		if (count > 0) {
			log.warn("서버 종료로 중단된 리포트 {}건을 FAILED로 변경", count);
		}
	}
}

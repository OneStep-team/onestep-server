package com.onestep.server.global.security;

/**
 * JWT에 담는 권한. Spring Security의 ROLE_ 권한으로 쓴다.
 * MEMBER: 로그인한 회원. 프로필 목록, 보호자 PIN 확인, 아이 게임 API를 쓸 수 있다.
 * GUARDIAN: 보호자 PIN까지 확인한 회원. 보호자 API 전체를 쓸 수 있다.
 */
public enum Role {

	MEMBER,
	GUARDIAN;

	public String authority() {
		return "ROLE_" + name();
	}
}

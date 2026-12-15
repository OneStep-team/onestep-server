package com.onestep.server.global.security;

public enum TokenMode {

	LOGIN,
	GUARDIAN;

	public String authority() {
		return "ROLE_" + name();
	}
}

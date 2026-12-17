package com.onestep.server.infra.ai;

import com.onestep.server.global.error.BusinessException;

public class AiCallException extends BusinessException {

	public AiCallException() {
		super(AiErrorCode.AI_UNAVAILABLE);
	}
}

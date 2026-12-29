package com.lucasmorialdo.sentinelstream.fraud_engine.exception;

import org.springframework.http.HttpStatus;

public class BadRequestException extends CustomException {
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 9211312094517046617L;

	public BadRequestException(String message) {
		super(HttpStatus.BAD_REQUEST, "BAD_REQUEST", message);
	}

	public BadRequestException(HttpStatus status, String code, String message) {
		super(status, code, message);
	}

}

package com.lucasmorialdo.sentinelstream.fraud_engine.exception;

import org.springframework.http.HttpStatus;

public abstract class CustomException extends RuntimeException {

	/**
	 * 
	 */
	private static final long serialVersionUID = 8786039566167335763L;
	private final HttpStatus status;
	private final String code;

	public CustomException(HttpStatus status, String code, String message) {
		super(message);
		this.status = status;
		this.code = code;
	}

	public HttpStatus getStatus() {
		return status;
	}

	public String getCode() {
		return code;
	}

}

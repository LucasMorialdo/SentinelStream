package com.lucasmorialdo.sentinelstream.fraud_engine.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends CustomException {
	
	/**
	 * 
	 */
	private static final long serialVersionUID = 6598324235890247306L;

	public ResourceNotFoundException(String message) {
		super(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", message);
	}
	
	public ResourceNotFoundException(HttpStatus status, String code, String message) {
		super(status, code, message);
	}

}

package com.lucasmorialdo.sentinelstream.fraud_engine.dto;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.StatusRevisaoAlerta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RevisaoAlertaRequest(
			@NotNull StatusRevisaoAlerta status,
			@NotBlank String justificativa
		) {

}

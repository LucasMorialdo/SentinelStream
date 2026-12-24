package com.lucasmorialdo.sentinelstream.fraud_engine.domain.model;

public record Localizacao(
			double latitude,
			double longitude,
			String cidade,
			String pais
		) {

}

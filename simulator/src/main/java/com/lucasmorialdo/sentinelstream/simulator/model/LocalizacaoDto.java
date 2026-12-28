package com.lucasmorialdo.sentinelstream.simulator.model;

public record LocalizacaoDto(
			double latitude,
			double longitude,
			String cidade,
			String pais
		) {

}

package com.lucasmorialdo.sentinelstream.simulator.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public record TransacaoEventoDto(
			String transacaoId,
			String contaId,
			BigDecimal valor,
			String moeda,
			String meioPagamento,
			LocalizacaoDto localizacao,
			Map<String, Object> detalhesPagamento,
			Instant ocorridaEm
		) {

}

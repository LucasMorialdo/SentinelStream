package com.lucasmorialdo.sentinelstream.fraud_engine.domain.model;

import java.math.BigDecimal;
import java.time.Instant;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.DetalhesPagamento;

public record TransacaoEvento(
			String transacaoId,
			String contaId,
			BigDecimal valor,
			String moeda,
			MeioPagamento meioPagamento,
			Localizacao localizacao,
			DetalhesPagamento detalhesPagamento,
			Instant ocorridaEm
		) {

}

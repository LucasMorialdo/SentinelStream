package com.lucasmorialdo.sentinelstream.fraud_engine.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.Localizacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.DetalhesPagamento;

public record TransacaoAuditResponse(
			String id,
			String transacaoId,
			String contaId,
			BigDecimal valor,
			String moeda,
			MeioPagamento meioPagamento,
			Localizacao localizacao,
			DetalhesPagamento detalhesPagamento,
			Instant ocorridaEm,
			Instant processadaEm,
			int score,
			DecisaoAntifraude decisao,
			List<RegraAcionada> regrasAcionadas
		) {
	
	public static TransacaoAuditResponse from(TransacaoAudit doc) {
		return new TransacaoAuditResponse(
					doc.getId(),
					doc.getTransacaoId(),
					doc.getContaId(),
					doc.getValor(),
					doc.getMoeda(),
					doc.getMeioPagamento(),
					doc.getLocalizacao(),
					doc.getDetalhesPagamento(),
					doc.getOcorridaEm(),
					doc.getProcessadaEm(),
					doc.getScore(),
					doc.getDecisao(),
					doc.getRegrasAcionadas()
				);
	}

}

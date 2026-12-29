package com.lucasmorialdo.sentinelstream.fraud_engine.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.AlertaFraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.StatusRevisaoAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;

public record AlertaFraudeResponse(
			String id,
			String transacaoId,
			String contaId,
			BigDecimal valor,
			MeioPagamento meioPagamento,
			int score,
			SeveridadeAlerta severidade,
			List<RegraAcionada> regrasAcionadas,
			StatusRevisaoAlerta statusRevisao,
			String justificativaRevisao,
			Instant criadoEm,
			Instant revisadoEm
		) {
	
	public static AlertaFraudeResponse from(AlertaFraude alerta) {
		return new AlertaFraudeResponse(
					alerta.getId(),
					alerta.getTransacaoId(),
					alerta.getContaId(),
					alerta.getValor(),
					alerta.getMeioPagamento(),
					alerta.getScore(),
					alerta.getSeveridade(),
					alerta.getRegrasAcionadas(),
					alerta.getStatusRevisao(),
					alerta.getJustificativaRevisao(),
					alerta.getCriadoEm(),
					alerta.getRevisadoEm()
				);
	}

}

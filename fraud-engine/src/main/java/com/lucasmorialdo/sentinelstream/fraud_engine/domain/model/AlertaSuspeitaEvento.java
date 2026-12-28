package com.lucasmorialdo.sentinelstream.fraud_engine.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;

public record AlertaSuspeitaEvento(
			String transacaoId,
			String contaId,
			BigDecimal valor,
			MeioPagamento meioPagamento,
			int score,
			SeveridadeAlerta severidade,
			List<RegraAcionada> regrasAcionadas,
			Instant detectadoEm
		) {

}

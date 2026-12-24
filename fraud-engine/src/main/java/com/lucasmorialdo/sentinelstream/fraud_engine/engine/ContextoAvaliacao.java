package com.lucasmorialdo.sentinelstream.fraud_engine.engine;

import java.util.List;
import java.util.Optional;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.TransacaoEvento;

public record ContextoAvaliacao(
			TransacaoEvento transacaoAtual,
			List<TransacaoAudit> historicoJanelaRecente,
			Optional<TransacaoAudit> ultimaTransacao
		) {

}

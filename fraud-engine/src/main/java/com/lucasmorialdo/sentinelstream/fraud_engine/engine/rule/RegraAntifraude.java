package com.lucasmorialdo.sentinelstream.fraud_engine.engine.rule;

import java.util.Optional;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.ContextoAvaliacao;

public interface RegraAntifraude {
	
	Optional<RegraAcionada> avaliar(ContextoAvaliacao contexto);

}

package com.lucasmorialdo.sentinelstream.fraud_engine.engine;

import java.util.List;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;

public record ResultadoAvaliacao(
			int score,
			DecisaoAntifraude decisao,
			SeveridadeAlerta severidade,
			List<RegraAcionada> regrasAcionadas
		) {

}

package com.lucasmorialdo.sentinelstream.fraud_engine.engine.rule;

import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.ContextoAvaliacao;

@Component
public class RajadaTentativasRule implements RegraAntifraude {
	
	private static final String CODIGO = "RAJADA_TENTATIVAS";
	private static final int PONTUACAO = 45;
	private static final long JANELA_SEGUNDOS = 60;
	private static final long LIMITE_ANTERIORES = 4;

	@Override
	public Optional<RegraAcionada> avaliar(ContextoAvaliacao contexto) {
		Instant agora = contexto.transacaoAtual().ocorridaEm();
		Instant inicioJanela = agora.minusSeconds(JANELA_SEGUNDOS);
		
		long anterioresNaJanela = contexto.historicoJanelaRecente().stream()
				.map(TransacaoAudit::getOcorridaEm)
				.filter(instante -> !instante.isBefore(inicioJanela) && !instante.isAfter(agora))
				.count();
		
		if (anterioresNaJanela >= LIMITE_ANTERIORES) {
			long totalTentativas = anterioresNaJanela + 1;
			
			String motivo = totalTentativas + " tentativas na mesma conta nos últimos " + JANELA_SEGUNDOS + "s (limite: " + LIMITE_ANTERIORES + ")";
			
			return Optional.of(new RegraAcionada(CODIGO, PONTUACAO, motivo));
		}
		
		return Optional.empty();
		
	}

}

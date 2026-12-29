package com.lucasmorialdo.sentinelstream.fraud_engine.metrics;

import java.util.List;

import org.springframework.stereotype.Component;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

@Component
public class SentinelMetrics {

	private final MeterRegistry meterRegistry;
	private final Timer avaliacaoTimer;

	public SentinelMetrics(MeterRegistry meterRegistry) {
		this.meterRegistry = meterRegistry;
		this.avaliacaoTimer = Timer.builder("sentinel.avaliacao.duracao")
				.description("Tempo de avaliacao de uma transacao no motor antifraude")
				.publishPercentileHistogram()
				.register(meterRegistry);
	}

	public MeterRegistry getMeterRegistry() {
		return meterRegistry;
	}

	public Timer getAvaliacaoTimer() {
		return avaliacaoTimer;
	}
	
	public Timer.Sample iniciarCronometro() {
		return Timer.start(this.meterRegistry);
	}
	
	public void finalizarCronometro(Timer.Sample sample) {
		if (sample != null) {
			sample.stop(avaliacaoTimer);
		}
	}
	
	public void registrarTransacaoProcessada(MeioPagamento meio, DecisaoAntifraude decisao) {
		Counter.builder("sentinel.transacoes.processadas")
			.description("Total de transacoes processadas")
			.tag("meio", meio.name())
			.tag("decisao", decisao.name())
			.register(this.meterRegistry)
			.increment();
	}
	
	public void registrarAlertasDisparados(SeveridadeAlerta severidade, List<RegraAcionada> regras) {
		
		regras.stream().forEach(regra -> {
			Counter.builder("sentinel.alertas.disparados")
				.description("Total de alertas disparados")
				.tag("regra", regra.codigoRegra())
				.tag("severidade", severidade.name())
				.register(this.meterRegistry)
				.increment();
		});
		
	}
	
	public void registrarMensagemDlt(String excecao) {
		Counter.builder("sentinel.dlt.mensagens")
			.description("Total de mensagens dlt recebidas")
			.tag("excecao", excecao)
			.register(this.meterRegistry)
			.increment();
	}

}

package com.lucasmorialdo.sentinelstream.fraud_engine.engine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.Localizacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.TransacaoEvento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadPix;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.ContextoAvaliacao;

public class RajadaTentativasRuleTest {
	
	private RajadaTentativasRule rule = new RajadaTentativasRule();
	
	private TransacaoEvento eventoExemplo() {
		return new TransacaoEvento(
					"tx-1", "conta-1", new BigDecimal("10.00"), "BRL", MeioPagamento.PIX,
					new Localizacao(-23.5505, -46.6333, "São Paulo", "BR"),
					new PayloadPix("chave", "Email", "Caixa"),
					Instant.parse("2026-12-24T12:00:00Z")
				);
	}
	
	private TransacaoAudit audit(Instant ocorridaEm) {
	    return new TransacaoAudit(
	            "tx-hist",
	            "conta-1",
	            new BigDecimal("100.00"),
	            "BRL",
	            MeioPagamento.PIX,
	            new Localizacao(-23.5505, -46.6333, "Sao Paulo", "BR"),
	            new PayloadPix("chave", "EMAIL", "Nubank"),
	            ocorridaEm,
	            ocorridaEm.plusSeconds(1),
	            0,
	            DecisaoAntifraude.APROVADA,
	            List.of()
	    );
	}
	
	@Test
	void transacoesAnterioresNosUltimos60sNaoDispara() {
		
		TransacaoEvento evento = eventoExemplo();
		
		Instant agora = Instant.parse("2026-12-24T12:00:00Z");
		
		List<TransacaoAudit> historico = List.of(
				audit(agora.minusSeconds(40)),
				audit(agora.minusSeconds(30)),
				audit(agora.minusSeconds(20))
				);
		
		ContextoAvaliacao ctx = new ContextoAvaliacao(evento,  historico, Optional.empty());
		
		Optional<RegraAcionada> acionada = rule.avaliar(ctx);
		
		assertEquals(Optional.empty(), acionada);
	}
	
	@Test
	void transacoesAnterioresNosUltimos60sDispara() {
		
		TransacaoEvento evento = eventoExemplo();
		
		Instant agora = Instant.parse("2026-12-24T12:00:00Z");
		
		List<TransacaoAudit> historico = List.of(
				audit(agora.minusSeconds(40)),
				audit(agora.minusSeconds(30)),
				audit(agora.minusSeconds(20)),
				audit(agora.minusSeconds(10))
				);
		
		ContextoAvaliacao ctx = new ContextoAvaliacao(evento,  historico, Optional.empty());
		
		RegraAcionada acionada = rule.avaliar(ctx).orElseThrow();
		
		assertEquals("RAJADA_TENTATIVAS", acionada.codigoRegra());
		assertEquals(45, acionada.pontuacao());
		
	}
	
	@Test
	void transacoesAnterioresMaisAntigasNaoDispara() {
		
		TransacaoEvento evento = eventoExemplo();
		
		Instant agora = Instant.parse("2026-12-24T12:00:00Z");
		
		List<TransacaoAudit> historico = List.of(
				audit(agora.minusSeconds(120)),
				audit(agora.minusSeconds(90)),
				audit(agora.minusSeconds(20)),
				audit(agora.minusSeconds(20)),
				audit(agora.minusSeconds(20))
				);
		
		ContextoAvaliacao ctx = new ContextoAvaliacao(evento,  historico, Optional.empty());
		
		Optional<RegraAcionada> acionada = rule.avaliar(ctx);
		
		assertEquals(Optional.empty(), acionada);
		
	}

}

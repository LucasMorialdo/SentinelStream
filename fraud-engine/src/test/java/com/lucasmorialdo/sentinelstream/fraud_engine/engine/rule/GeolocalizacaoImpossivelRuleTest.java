package com.lucasmorialdo.sentinelstream.fraud_engine.engine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.Duration;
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

public class GeolocalizacaoImpossivelRuleTest {
	
	private GeolocalizacaoImpossivelRule rule = new GeolocalizacaoImpossivelRule();
	
	private final Localizacao saoPaulo = new Localizacao(-23.5505, -46.6333, "São Paulo", "BR");
	private final Localizacao manaus = new Localizacao(-3.1190, -60.0217, "Manaus", "BR");
	
	private TransacaoEvento eventoExemplo() {
		return new TransacaoEvento(
					"tx-1", "conta-1", new BigDecimal("10.00"), "BRL", MeioPagamento.PIX,
					new Localizacao(-23.5505, -46.6333, "São Paulo", "BR"),
					new PayloadPix("chave", "Email", "Caixa"),
					Instant.parse("2026-12-24T12:00:00Z")
				);
	}
	
	private TransacaoAudit audit(Localizacao localizacao, Instant ocorridaEm) {
	    return new TransacaoAudit(
	            "tx-hist",
	            "conta-1",
	            new BigDecimal("100.00"),
	            "BRL",
	            MeioPagamento.PIX,
	            localizacao,
	            new PayloadPix("chave", "EMAIL", "Nubank"),
	            ocorridaEm,
	            ocorridaEm.plusSeconds(1),
	            0,
	            DecisaoAntifraude.APROVADA,
	            List.of()
	    );
	}
	
	@Test
	void primeiraTransacaoDaContaNaoDispara() {
		
		TransacaoEvento evento = eventoExemplo();
		
		ContextoAvaliacao ctx = new ContextoAvaliacao(evento,  List.of(), Optional.empty());
		
		Optional<RegraAcionada> acionada = rule.avaliar(ctx);
		
		assertEquals(Optional.empty(), acionada);
		
	}
	
	@Test
	void mesmaCidadeNaoDispara() {
		
		TransacaoEvento evento = eventoExemplo();
		
		Instant agora = Instant.parse("2026-12-24T12:00:00Z");
		
		ContextoAvaliacao ctx = new ContextoAvaliacao(evento,  List.of(), Optional.of(audit(saoPaulo, agora.minusSeconds(10))));
		
		Optional<RegraAcionada> acionada = rule.avaliar(ctx);
		
		assertEquals(Optional.empty(), acionada);
		
	}
	
	@Test
	void geolocalizacaoImpossivelDispara() {
		
		TransacaoEvento evento = eventoExemplo();
		
		Instant agora = Instant.parse("2026-12-24T12:00:00Z");
		
		ContextoAvaliacao ctx = new ContextoAvaliacao(evento,  List.of(), Optional.of(audit(manaus, agora.minusSeconds(600))));
		
		RegraAcionada acionada = rule.avaliar(ctx).orElseThrow();
		
		assertEquals("GEOLOCALIZACAO_IMPOSSIVEL", acionada.codigoRegra());
		assertEquals(60, acionada.pontuacao());
		
	}
	
	@Test
	void transacoesLugaresDiferentesMomentosDiferentesNaoDispara() {
		
		TransacaoEvento evento = eventoExemplo();
		
		Instant agora = Instant.parse("2026-12-24T12:00:00Z");
		
		List<TransacaoAudit> historico = List.of(
					audit(saoPaulo, agora.minusSeconds(40)),
					audit(saoPaulo, agora.minusSeconds(40))
				);
		
		ContextoAvaliacao ctx = new ContextoAvaliacao(evento,  historico, Optional.of(audit(manaus, agora.minus(Duration.ofHours(5)))));
		
		Optional<RegraAcionada> acionada = rule.avaliar(ctx);
		
		assertEquals(Optional.empty(), acionada);
		
	}
	
	@Test
	void transacoesMesmoMomentoLocalizacaoDiferente() {
		
		TransacaoEvento evento = eventoExemplo();
		
		Instant agora = Instant.parse("2026-12-24T12:00:00Z");
		
		ContextoAvaliacao ctx = new ContextoAvaliacao(evento,  List.of(), Optional.of(audit(manaus, agora)));
		
		RegraAcionada acionada = rule.avaliar(ctx).orElseThrow();
		
		assertEquals("GEOLOCALIZACAO_IMPOSSIVEL", acionada.codigoRegra());
		assertEquals(60, acionada.pontuacao());
		
	}

}

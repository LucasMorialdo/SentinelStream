package com.lucasmorialdo.sentinelstream.fraud_engine.engine.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

public class ValorAtipicoRuleTest {
	
	private final ValorAtipicoRule rule = new ValorAtipicoRule();
	
	private TransacaoEvento evento(BigDecimal valor, MeioPagamento meio) {
		return new TransacaoEvento(
					"tx-1", "conta-1", valor, "BRL", meio,
					new Localizacao(-23.5505, -46.6333, "São Paulo", "BR"),
					new PayloadPix("chave", "Email", "Caixa"),
					Instant.parse("2026-12-24T12:00:00Z")
				);
	}
	
	private TransacaoAudit audit(BigDecimal valor) {
	    Instant agora = Instant.parse("2026-12-24T12:00:00Z");
	    return new TransacaoAudit(
	            "tx-hist",
	            "conta-1",
	            valor,
	            "BRL",
	            MeioPagamento.PIX,
	            new Localizacao(-23.5505, -46.6333, "Sao Paulo", "BR"),
	            new PayloadPix("chave", "EMAIL", "Nubank"),
	            agora.minusSeconds(30),
	            agora.minusSeconds(29),
	            0,
	            DecisaoAntifraude.APROVADA,
	            List.of()
	    );
	}
	
	@Test
	void naoDeveDispararQuandoPixEstaExatamenteNoTetoEHistoricoVazio() {
		
		ContextoAvaliacao contexto = new ContextoAvaliacao(evento(new BigDecimal("5000.00"), MeioPagamento.PIX), List.of(), Optional.empty());
		
		Optional<RegraAcionada> resultado = rule.avaliar(contexto);
		
		assertTrue(resultado.isEmpty());
		
	}
	
	@Test
	void deveDispararQuandoPixUltrapassaTeto() {
		
		ContextoAvaliacao contexto = new ContextoAvaliacao(evento(new BigDecimal("5000.01"), MeioPagamento.PIX), List.of(), Optional.empty());
		
		RegraAcionada acionada = rule.avaliar(contexto).orElseThrow();
		
		assertEquals("VALOR_ATIPICO", acionada.codigoRegra());
		assertEquals(35, acionada.pontuacao());
		
	}
	
	@Test
	void deveDispararTresTransacoesNaJanelaMedia100Atual600() {
		
		List<TransacaoAudit> historico = List.of(
				audit(new BigDecimal("100.00")),
				audit(new BigDecimal("100.00")),
				audit(new BigDecimal("100.00"))
				);
		
		ContextoAvaliacao ctx = new ContextoAvaliacao(evento(new BigDecimal("600.00"), MeioPagamento.PIX),  historico, Optional.empty());
		
		RegraAcionada acionada = rule.avaliar(ctx).orElseThrow();
		
		assertEquals("VALOR_ATIPICO", acionada.codigoRegra());
		assertEquals(35, acionada.pontuacao());
		
	}
	
	@Test
	void naoDeveDispararTresTransacoesNaJanelaMedia10Minimo500Atual100() {
		
		List<TransacaoAudit> historico = List.of(
				audit(new BigDecimal("10.00")),
				audit(new BigDecimal("10.00")),
				audit(new BigDecimal("10.00"))
				);
		
		ContextoAvaliacao ctx = new ContextoAvaliacao(evento(new BigDecimal("100.00"), MeioPagamento.PIX),  historico, Optional.empty());
		
		Optional<RegraAcionada> acionada = rule.avaliar(ctx);
		
		assertEquals(Optional.empty(), acionada);
		
	}

}

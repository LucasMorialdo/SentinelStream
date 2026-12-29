package com.lucasmorialdo.sentinelstream.fraud_engine.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.Localizacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadPix;
import com.lucasmorialdo.sentinelstream.fraud_engine.dto.TransacaoAuditResponse;
import com.lucasmorialdo.sentinelstream.fraud_engine.exception.ResourceNotFoundException;
import com.lucasmorialdo.sentinelstream.fraud_engine.repository.TransacaoAuditRepository;

@ExtendWith(MockitoExtension.class)
public class TransacaoConsultaServiceTest {

	@Mock
	private TransacaoAuditRepository taRepository;
	@Mock
	private MongoTemplate mongoTemplate;
	
	private TransacaoConsultaService service;
	
	@BeforeEach
	void setUp() {
		service = new TransacaoConsultaService(taRepository, mongoTemplate);
	}
	
	private TransacaoAudit transacaoValida(String transacaoId) {
	    Instant agora = Instant.parse("2026-12-28T12:00:00Z");
	    return new TransacaoAudit(
	            "mongo-id-1",
	            transacaoId,
	            "conta-1",
	            new BigDecimal("250.00"),
	            "BRL",
	            MeioPagamento.PIX,
	            new Localizacao(-23.5505, -46.6333, "Sao Paulo", "BR"),
	            new PayloadPix("chave@email.com", "EMAIL", "Nubank"),
	            agora,
	            agora.plusMillis(20),
	            0,
	            DecisaoAntifraude.APROVADA,
	            List.of()
	    );
	}
	
	@Test
	void deveBuscarTransacaoPorTransacaoId() {
		
		Instant agora = Instant.parse("2026-12-28T12:00:00Z");
		
		TransacaoAudit transacao = transacaoValida("tx-sucesso-1");
		
		when(taRepository.findByTransacaoId("tx-sucesso-1")).thenReturn(Optional.of(transacao));
		
		TransacaoAuditResponse response = service.buscarPorTransacaoId("tx-sucesso-1");
		
		assertEquals("mongo-id-1", response.id());
		assertEquals("tx-sucesso-1", response.transacaoId());
		assertEquals("conta-1", response.contaId());
		assertEquals(new BigDecimal("250.00"), response.valor());
		assertEquals("BRL", response.moeda());
		assertEquals(MeioPagamento.PIX, response.meioPagamento());
		assertEquals(new Localizacao(-23.5505, -46.6333, "Sao Paulo", "BR"), response.localizacao());
		assertEquals(new PayloadPix("chave@email.com", "EMAIL", "Nubank"), response.detalhesPagamento());
		assertEquals(agora, response.ocorridaEm());
		assertEquals(agora.plusMillis(20), response.processadaEm());
		assertEquals(0, response.score());
		assertEquals(DecisaoAntifraude.APROVADA, response.decisao());
		assertEquals(List.of(), response.regrasAcionadas());
		
		verify(taRepository).findByTransacaoId("tx-sucesso-1");
		
		
	}
	
	@Test
	void deveLancarNotFoundQuandoTransacaoNaoExiste() {
		
		when(taRepository.findByTransacaoId("tx-inexistente")).thenReturn(Optional.empty());
		
		assertThrows(ResourceNotFoundException.class, () -> service.buscarPorTransacaoId("tx-inexistente"));
		
		verify(taRepository).findByTransacaoId("tx-inexistente");
		
	}
	
}

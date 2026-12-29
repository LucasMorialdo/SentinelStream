package com.lucasmorialdo.sentinelstream.fraud_engine.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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

import com.lucasmorialdo.sentinelstream.fraud_engine.document.AlertaFraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.StatusRevisaoAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.dto.AlertaFraudeResponse;
import com.lucasmorialdo.sentinelstream.fraud_engine.dto.RevisaoAlertaRequest;
import com.lucasmorialdo.sentinelstream.fraud_engine.exception.BadRequestException;
import com.lucasmorialdo.sentinelstream.fraud_engine.exception.ResourceNotFoundException;
import com.lucasmorialdo.sentinelstream.fraud_engine.repository.AlertaFraudeRepository;

@ExtendWith(MockitoExtension.class)
public class AlertaServiceTest {
	
	@Mock
	private AlertaFraudeRepository afRepository;
	@Mock
	private MongoTemplate mongoTemplate;

	private AlertaService service;
	
	@BeforeEach
	void setUp() {
		service = new AlertaService(afRepository, mongoTemplate);
	}
	
	private AlertaFraude alertaAberto(String id) {
	    return new AlertaFraude(
	            id,
	            "tx-1",
	            "conta-1",
	            new BigDecimal("8000.00"),
	            MeioPagamento.PIX,
	            95,
	            SeveridadeAlerta.CRITICA,
	            List.of(new RegraAcionada("GEOLOCALIZACAO_IMPOSSIVEL", 60, "viagem")),
	            StatusRevisaoAlerta.ABERTO,
	            null,
	            Instant.parse("2026-12-28T12:00:00Z"),
	            null
	    );
	}

	@Test
	void deveBuscarAlertaPorId() {
		
		AlertaFraude alerta = alertaAberto("id-alerta-1");
		
		when(afRepository.findById("id-alerta-1")).thenReturn(Optional.of(alerta));
		
		AlertaFraudeResponse response = service.buscarPorId(alerta.getId());
		
		assertEquals(alerta.getId(), response.id());
		assertEquals(alerta.getTransacaoId(), response.transacaoId());
		assertEquals(alerta.getContaId(), response.contaId());
		assertEquals(alerta.getValor(), response.valor());
		assertEquals(alerta.getMeioPagamento(), response.meioPagamento());
		assertEquals(alerta.getScore(), response.score());
		assertEquals(alerta.getSeveridade(), response.severidade());
		assertEquals(alerta.getRegrasAcionadas(), response.regrasAcionadas());
		assertEquals(alerta.getStatusRevisao(), response.statusRevisao());
		assertEquals(alerta.getJustificativaRevisao(), response.justificativaRevisao());
		assertEquals(alerta.getCriadoEm(), response.criadoEm());
		
		verify(afRepository).findById("id-alerta-1");
		
	}
	
	@Test
	void deveLancarNotFoundQuandoAlertaNaoExiste() {
		
		when(afRepository.findById("id-inexistente")).thenReturn(Optional.empty());
		
		assertThrows(ResourceNotFoundException.class, () -> service.buscarPorId("id-inexistente"));
		
		verify(afRepository).findById("id-inexistente");
		
	}
	
	@Test
	void deveRegistrarRevisaoComSucesso() {
		
		AlertaFraude alerta = alertaAberto("id-revisao");
		RevisaoAlertaRequest request = new RevisaoAlertaRequest(StatusRevisaoAlerta.CONFIRMADO_FRAUDE, "Confirmado com titular");
		
		when(afRepository.findById("id-revisao")).thenReturn(Optional.of(alerta));
		when(afRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
		
		AlertaFraudeResponse response = service.registrarRevisao(alerta.getId(), request);
		
		assertEquals(StatusRevisaoAlerta.CONFIRMADO_FRAUDE, response.statusRevisao());
		assertEquals("Confirmado com titular", response.justificativaRevisao());
		assertNotNull(response.revisadoEm());
		
		verify(afRepository).save(alerta);
		
	}
	
	@Test
	void deveLancarBadRequestQuandoStatusForAberto() {
		
		AlertaFraude alerta = alertaAberto("alerta-1");
		RevisaoAlertaRequest request = new RevisaoAlertaRequest(StatusRevisaoAlerta.ABERTO, "Revisão aberta");
		
		when(afRepository.findById("alerta-1")).thenReturn(Optional.of(alerta));
		
		assertThrows(BadRequestException.class, () -> service.registrarRevisao(alerta.getId(), request));
		
		verify(afRepository, never()).save(any());
		
	}
	
}

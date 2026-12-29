package com.lucasmorialdo.sentinelstream.fraud_engine.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.AlertaFraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.StatusRevisaoAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.Localizacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.DetalhesPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadBoleto;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadCartao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadPix;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
public class TransacaoAuditRepositoryTest {
	
	@Autowired
	private TransacaoAuditRepository transacaoAuditRepository;
	@Autowired
	private AlertaFraudeRepository alertaFraudeRepository;
	
	@BeforeEach
	@AfterEach
	void limparBanco() {
		transacaoAuditRepository.deleteAll();
		alertaFraudeRepository.deleteAll();
	}
	
	private TransacaoAudit criarTransacao(String transacaoId, String contaId, BigDecimal valor, Instant ocorridaEm, DetalhesPagamento detalhes) {
		return new TransacaoAudit(
				transacaoId, 
				contaId, 
				valor, 
				"BRL", 
				detalhes.meioPagamento(), 
				new Localizacao(-23.5505, -46.6333, "São Paulo", "BR"), 
				detalhes, 
				ocorridaEm, 
				ocorridaEm.plusMillis(20), 
				0, 
				DecisaoAntifraude.APROVADA, 
				List.of()
			);
	}
	
	@Test 
	void devePersistirERecuperarPayloadsPolimorficos() {
		
		Instant agora = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		
		TransacaoAudit txPix = criarTransacao("tx-pix-1", "conta-1", new BigDecimal("250.50"), agora, new PayloadPix("teste@email.com", "EMAIL", "Caixa"));
		
		TransacaoAudit txCartao = criarTransacao("tx-cartao-1", "conta-1", new BigDecimal("1200.00"), agora, new PayloadCartao("4321", "VISA", "CREDITO", "5411", false));
		
		TransacaoAudit txBoleto = criarTransacao("tx-boleto-1", "conta-1", new BigDecimal("89.90"), agora, new PayloadBoleto("34191.79001", "Itau", LocalDate.of(2026, 12, 30)));
		
		transacaoAuditRepository.saveAll(List.of(txPix, txCartao, txBoleto));
		
		TransacaoAudit pixLido = transacaoAuditRepository.findByTransacaoId("tx-pix-1").orElseThrow();
		TransacaoAudit cartaoLido = transacaoAuditRepository.findByTransacaoId("tx-cartao-1").orElseThrow();
		TransacaoAudit boletoLido = transacaoAuditRepository.findByTransacaoId("tx-boleto-1").orElseThrow();
		
		assertNotNull(pixLido.getId());
		assertEquals(0, new BigDecimal("250.50").compareTo(pixLido.getValor()));
		
		PayloadPix payloadPix = assertInstanceOf(PayloadPix.class, pixLido.getDetalhesPagamento());
		assertEquals("teste@email.com", payloadPix.chavePix());
		
		PayloadCartao payloadCartao = assertInstanceOf(PayloadCartao.class, cartaoLido.getDetalhesPagamento());
		assertEquals("4321", payloadCartao.ultimos4Digitos());
		assertFalse(payloadCartao.presencial());
		
		PayloadBoleto payloadBoleto = assertInstanceOf(PayloadBoleto.class, boletoLido.getDetalhesPagamento());
		assertEquals("Itau", payloadBoleto.bancoEmissor());
		
	}
	
	@Test
	void deveBuscarTransacoesNaJanelaEmOrdemDecrescente() {
		
		Instant agora = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		
		TransacaoAudit txPixAntiga = criarTransacao("tx-pix-antiga", "conta-1", new BigDecimal("250.50"), agora.minusSeconds(120), new PayloadPix("teste@email.com", "EMAIL", "Caixa"));
		
		TransacaoAudit txPixJanela1 = criarTransacao("tx-janela-1", "conta-1", new BigDecimal("350.50"), agora.minusSeconds(30), new PayloadPix("teste@email.com", "EMAIL", "Caixa"));
		
		TransacaoAudit txPixJanela2 = criarTransacao("tx-janela-2", "conta-1", new BigDecimal("450.50"), agora.minusSeconds(10), new PayloadPix("teste@email.com", "EMAIL", "Caixa"));
		
		TransacaoAudit txPixOutraConta = criarTransacao("tx-outra-conta", "conta-2", new BigDecimal("250.50"), agora.minusSeconds(20), new PayloadPix("teste@email.com", "EMAIL", "Caixa"));
		
		transacaoAuditRepository.saveAll(List.of(txPixAntiga, txPixJanela1, txPixJanela2, txPixOutraConta));
		
		List<TransacaoAudit> resultado = transacaoAuditRepository.findByContaIdAndOcorridaEmBetweenOrderByOcorridaEmDesc("conta-1", agora.minusSeconds(60), agora);
		
		assertEquals(2, resultado.size());
		assertEquals("tx-janela-2", resultado.get(0).getTransacaoId());
		assertEquals("tx-janela-1", resultado.get(1).getTransacaoId());
		
	}
	
	@Test
	void deveBuscarUltimaTransacaoAnteriorDaConta() {
		
		Instant agora = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		
		TransacaoAudit txPixJanela1 = criarTransacao("tx-janela-1", "conta-1", new BigDecimal("350.50"), agora.minusSeconds(50), new PayloadPix("teste@email.com", "EMAIL", "Caixa"));
		
		TransacaoAudit txPixJanela2 = criarTransacao("tx-janela-2", "conta-1", new BigDecimal("450.50"), agora.minusSeconds(15), new PayloadPix("teste@email.com", "EMAIL", "Caixa"));
		
		transacaoAuditRepository.saveAll(List.of(txPixJanela1, txPixJanela2));
		
		Optional<TransacaoAudit> txLida = transacaoAuditRepository.findTopByContaIdAndOcorridaEmBeforeOrderByOcorridaEmDesc("conta-1", agora);
		
		assertTrue(txLida.isPresent());
		assertEquals(agora.minusSeconds(15), txLida.get().getOcorridaEm());
		assertEquals(Optional.empty(), transacaoAuditRepository.findTopByContaIdAndOcorridaEmBeforeOrderByOcorridaEmDesc("conta-inexistete", agora));
		
	}
	
	@Test
	void deveRegistrarRevisaoNoAlertaEImpedirDuplicata() {
		
		Instant agora = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		
		AlertaFraude alerta = new AlertaFraude("tx-alerta-1", "conta-1", new BigDecimal("350.50"), MeioPagamento.PIX, 50, SeveridadeAlerta.MEDIA, List.of(new RegraAcionada("99", 50, "teste")), agora.minusSeconds(60));
		
		assertEquals(StatusRevisaoAlerta.ABERTO, alerta.getStatusRevisao());
		
		alerta =alertaFraudeRepository.save(alerta);
		
		alerta.registrarRevisao(StatusRevisaoAlerta.CONFIRMADO_FRAUDE, "Confirmado com titular", agora);
		
		alerta = alertaFraudeRepository.save(alerta);
		
		AlertaFraude resultado = alertaFraudeRepository.findByTransacaoId("tx-alerta-1").orElseThrow();
		
		assertEquals(StatusRevisaoAlerta.CONFIRMADO_FRAUDE, resultado.getStatusRevisao());
		assertNotNull(resultado.getJustificativaRevisao());
		assertNotNull(resultado.getRevisadoEm());
		
		AlertaFraude duplicata = new AlertaFraude("tx-alerta-1", "conta-1", new BigDecimal("20.00"), MeioPagamento.CARTAO, 50, SeveridadeAlerta.BAIXA, List.of(new RegraAcionada("99", 50, "teste")), agora.minusSeconds(30));
		
		assertThrows(DuplicateKeyException.class, () -> alertaFraudeRepository.save(duplicata));
		
	}
	
	@Test
	void deveLancarExcecaoAoSalvarTransacaoIdDuplicado() {
		
		Instant agora = Instant.now().truncatedTo(ChronoUnit.MILLIS);
		
		TransacaoAudit txPix = criarTransacao("tx-janela-1", "conta-1", new BigDecimal("350.50"), agora.minusSeconds(30), new PayloadPix("teste@email.com", "EMAIL", "Caixa"));
		
		TransacaoAudit txPixDuplicado = criarTransacao("tx-janela-1", "conta-1", new BigDecimal("450.50"), agora.minusSeconds(10), new PayloadPix("teste@email.com", "EMAIL", "Caixa"));
		
		txPix = transacaoAuditRepository.save(txPix);
		
		assertThrows(DuplicateKeyException.class, () -> transacaoAuditRepository.save(txPixDuplicado));
		
	}

}

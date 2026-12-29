package com.lucasmorialdo.sentinelstream.fraud_engine.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.AlertaFraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.StatusRevisaoAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.Localizacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadPix;
import com.lucasmorialdo.sentinelstream.fraud_engine.dto.ResumoEstatisticasResponse;
import com.lucasmorialdo.sentinelstream.fraud_engine.repository.AlertaFraudeRepository;
import com.lucasmorialdo.sentinelstream.fraud_engine.repository.TransacaoAuditRepository;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
public class EstatisticaServiceIntegrationTest {
	
	@Autowired
	private TransacaoAuditRepository taRepository;
	@Autowired
	private AlertaFraudeRepository afRepository;
	
	@Autowired
	private EstatisticaService service;
	
	@BeforeEach
	@AfterEach
	void limparBanco() {
		taRepository.deleteAll();
		afRepository.deleteAll();
	}
	
	private TransacaoAudit transacao(String transacaoId, BigDecimal valor, DecisaoAntifraude decisao) {
	    Instant agora = Instant.parse("2026-12-28T12:00:00Z");
	    return new TransacaoAudit(
	            transacaoId,
	            "conta-1",
	            valor,
	            "BRL",
	            MeioPagamento.PIX,
	            new Localizacao(-23.5505, -46.6333, "Sao Paulo", "BR"),
	            new PayloadPix("chave@email.com", "EMAIL", "Nubank"),
	            agora,
	            agora.plusMillis(20),
	            decisao == DecisaoAntifraude.APROVADA ? 0 : 95,
	            decisao,
	            List.of()
	    );
	}

	private AlertaFraude alerta(String transacaoId, List<RegraAcionada> regras) {
	    return new AlertaFraude(
	            transacaoId,
	            "conta-1",
	            new BigDecimal("8000.00"),
	            MeioPagamento.PIX,
	            95,
	            SeveridadeAlerta.CRITICA,
	            regras,
	            Instant.parse("2026-12-28T12:00:00Z")
	    );
	}
	
	@Test
	void deveRetornarResumoZeradoQuandoBancoVazio() {
		
		ResumoEstatisticasResponse resumo = service.obterResumo();
		
		assertEquals(0, resumo.totalTransacoes());
		assertEquals(0, BigDecimal.ZERO.compareTo(resumo.volumeFinanceiroTotal()));
		assertTrue(resumo.transacoesPorDecisao().isEmpty());
		assertEquals(0, resumo.totalAlertas());
		assertTrue(resumo.alertasPorStatus().isEmpty());
		assertTrue(resumo.rankingRegras().isEmpty());
		
	}
	
	@Test
	void deveCalcularResumoERankingRegrasCorretamente() {
		
		TransacaoAudit transacao1 = transacao("tx-1", new BigDecimal("100.00"), DecisaoAntifraude.APROVADA);
		TransacaoAudit transacao2 = transacao("tx-2", new BigDecimal("200.00"), DecisaoAntifraude.APROVADA);
		TransacaoAudit transacao3 = transacao("tx-3", new BigDecimal("8000.00"), DecisaoAntifraude.SUSPEITA);
		
		taRepository.saveAll(List.of(transacao1, transacao2, transacao3));
		
		AlertaFraude alerta1 = alerta("tx-3", List.of(new RegraAcionada("VALOR_ATIPICO", 35, "Valor acima do teto permitido!"), new RegraAcionada("GEOLOCALIZACAO_IMPOSSIVEL", 60, "\"Duas transações ocorrendo em localizações diferentes em um intervalo de tempo impossível dado o deslocamento")));
		AlertaFraude alerta2 = alerta("tx-4", List.of(new RegraAcionada("VALOR_ATIPICO", 35, "Valor acima do teto permitido!")));
		alerta2.registrarRevisao(StatusRevisaoAlerta.CONFIRMADO_FRAUDE, "confirmado", Instant.now());
		
		afRepository.saveAll(List.of(alerta1, alerta2));

		ResumoEstatisticasResponse resumo = service.obterResumo();
		
		assertEquals(3, resumo.totalTransacoes());
		assertEquals(0, new BigDecimal("8300.00").compareTo(resumo.volumeFinanceiroTotal()));
		assertEquals(2, resumo.totalAlertas());
		assertEquals(2L, resumo.transacoesPorDecisao().get("APROVADA"));
		assertEquals(1L, resumo.transacoesPorDecisao().get("SUSPEITA"));
		assertEquals("VALOR_ATIPICO", resumo.rankingRegras().get(0).codigoRegra());
		assertEquals(2L, resumo.rankingRegras().get(0).quantidade());
		assertEquals("GEOLOCALIZACAO_IMPOSSIVEL", resumo.rankingRegras().get(1).codigoRegra());
		assertEquals(1L, resumo.rankingRegras().get(1).quantidade());
		
	}

}

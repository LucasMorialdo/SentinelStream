package com.lucasmorialdo.sentinelstream.fraud_engine.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.kafka.core.KafkaTemplate;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.AlertaFraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.Localizacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.TransacaoEvento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.DetalhesPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadBoleto;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadCartao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadPix;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.AvaliadorFraudeService;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.ResultadoAvaliacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.metrics.SentinelMetrics;
import com.lucasmorialdo.sentinelstream.fraud_engine.repository.AlertaFraudeRepository;
import com.lucasmorialdo.sentinelstream.fraud_engine.repository.TransacaoAuditRepository;

import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
public class ProcessadorTransacaoServiceTest {
	
	@Mock
	private TransacaoAuditRepository taRepository;
	@Mock
	private AlertaFraudeRepository afRepository;
	@Mock
	private AvaliadorFraudeService avfService;
	@Mock
	private KafkaTemplate<String, String> kafkaTemplate;
	@Mock
	private SentinelMetrics metrics;
	
	private JsonMapper jsonMapper = JsonMapper.builder().build();
	
	private ProcessadorTransacaoService service;
	
	private static final List<String> BANCOS = List.of("Nubank", "Itau", "Bradesco", "Inter", "Caixa");
	private static final List<String> BANDEIRAS = List.of("VISA", "MASTERCARD", "ELO");
	
	private static final List<Localizacao> CIDADES = List.of(
				new Localizacao(-23.5505, -46.6333, "São Paulo", "BR"),
				new Localizacao(-22.9068, -43.1729, "Rio de Janeiro", "BR"),
				new Localizacao(-19.9167, -43.9345, "Belo Horizonte", "BR"),
				new Localizacao(-25.4284, -49.2733, "Curitiba", "BR"),
				new Localizacao(-3.1190, -60.0217, "Manaus", "BR")
			);
	
	private String sortear(List<String> opcoes) {
		return opcoes.get(ThreadLocalRandom.current().nextInt(opcoes.size()));
	}
	
	private DetalhesPagamento criarDetalhes(MeioPagamento meio, String contaId) {
		
		return switch(meio) {
			case MeioPagamento.PIX -> new PayloadPix(contaId + "@email.com", "email", sortear(BANCOS));
			case MeioPagamento.CARTAO -> new PayloadCartao("9999", 
					BANDEIRAS.get(0), 
					"CREDITO", 
					"5411", 
					true);
			case MeioPagamento.BOLETO -> new PayloadBoleto("34191." + String.valueOf(99999), 
					BANCOS.get(0), 
					LocalDate.now().plusDays(5));
			default -> throw new IllegalArgumentException("Meio invalido: " + meio);
		};
		
	}
	
	private TransacaoEvento eventoValido(String transacaoId, String contaId) {
		
		BigDecimal valor = new BigDecimal("150.00");
		String moeda = "BRL";
		MeioPagamento meioPagamento = MeioPagamento.PIX;
		Localizacao localizacao = CIDADES.get(0);
		DetalhesPagamento detalhes = criarDetalhes(meioPagamento, contaId);
		Instant ocorridaEm = Instant.now();
		
		return new TransacaoEvento(transacaoId, contaId, valor, moeda, meioPagamento, localizacao, detalhes, ocorridaEm);
		
	}
	
	@BeforeEach
	void setUp() {
		service = new ProcessadorTransacaoService(taRepository, afRepository, avfService, kafkaTemplate, jsonMapper, metrics);
	}

	@Test
	void deveSalvarAuditoriaAlertaEPublicarQuandoSuspeita() {
		
		TransacaoEvento evento = eventoValido("tx-1", "conta-1");
		ResultadoAvaliacao resultadoSuspeito = new ResultadoAvaliacao(95, DecisaoAntifraude.SUSPEITA, SeveridadeAlerta.CRITICA, List.of(new RegraAcionada("GEOLOCALIZACAO_IMPOSSIVEL", 60, "viagem")));
		
		when(taRepository.existsByTransacaoId("tx-1")).thenReturn(false);
		when(taRepository.findByContaIdAndOcorridaEmBetweenOrderByOcorridaEmDesc(any(), any(), any())).thenReturn(List.of());
		when(taRepository.findTopByContaIdAndOcorridaEmBeforeOrderByOcorridaEmDesc(any(), any())).thenReturn(Optional.empty());
		when(avfService.avaliar(any())).thenReturn(resultadoSuspeito);
		
		service.processar(evento);
		
		verify(taRepository).save(any(TransacaoAudit.class));
		verify(afRepository).save(any(AlertaFraude.class));
		verify(kafkaTemplate).send(eq("transacoes.suspeitas"), eq("conta-1"), anyString());
		
		verify(metrics).registrarTransacaoProcessada(evento.meioPagamento(), resultadoSuspeito.decisao());
		
	}
	
	@Test
	void deveLancarExcecaoQuandoEventoInvalido() {
		
		assertThrows(IllegalArgumentException.class, () -> service.processar(null));
		
		verifyNoInteractions(taRepository, afRepository, kafkaTemplate);
		
	}
	
	@Test
	void deveIgnorarQuandoTransacaoJaProcessada() {
		
		when(taRepository.existsByTransacaoId("tx-1")).thenReturn(true);
		
		service.processar(eventoValido("tx-1", "conta-1"));
		
		verify(taRepository, never()).save(any());
		
		verifyNoInteractions(afRepository, kafkaTemplate);
		
	}
	
	@Test 
	void deveIgnorarEmRaceConditionDuplicationKey() {
		
		TransacaoEvento evento = eventoValido("tx-1", "conta-1");
		ResultadoAvaliacao resultadoSuspeito = new ResultadoAvaliacao(95, DecisaoAntifraude.SUSPEITA, SeveridadeAlerta.CRITICA, List.of(new RegraAcionada("GEOLOCALIZACAO_IMPOSSIVEL", 60, "viagem")));
		
		when(taRepository.existsByTransacaoId(evento.transacaoId())).thenReturn(false);
		when(taRepository.findByContaIdAndOcorridaEmBetweenOrderByOcorridaEmDesc(any(), any(), any())).thenReturn(List.of());
		when(taRepository.findTopByContaIdAndOcorridaEmBeforeOrderByOcorridaEmDesc(any(), any())).thenReturn(Optional.empty());
		when(avfService.avaliar(any())).thenReturn(resultadoSuspeito);
		
		when(taRepository.save(any())).thenThrow(new DuplicateKeyException("dup"));
		
		service.processar(evento);
		
		verifyNoInteractions(afRepository, kafkaTemplate);
		
	}
	
	@Test
	void deveSalvarApenasAuditoriaQuandoAprovada() {
		
		TransacaoEvento evento = eventoValido("tx-1", "conta-1");
		
		ResultadoAvaliacao resultado = new ResultadoAvaliacao(0, DecisaoAntifraude.APROVADA, null, List.of());
		
		when(avfService.avaliar(any())).thenReturn(resultado);
		
		service.processar(evento);
		
		verify(taRepository).save(any(TransacaoAudit.class));
		verifyNoInteractions(afRepository, kafkaTemplate);
		
		verify(metrics).registrarTransacaoProcessada(evento.meioPagamento(), resultado.decisao());
		
	}

}

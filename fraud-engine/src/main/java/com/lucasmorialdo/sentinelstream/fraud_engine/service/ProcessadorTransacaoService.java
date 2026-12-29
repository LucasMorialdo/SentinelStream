package com.lucasmorialdo.sentinelstream.fraud_engine.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.AlertaFraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.AlertaSuspeitaEvento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.TransacaoEvento;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.AvaliadorFraudeService;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.ContextoAvaliacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.ResultadoAvaliacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.metrics.SentinelMetrics;
import com.lucasmorialdo.sentinelstream.fraud_engine.repository.AlertaFraudeRepository;
import com.lucasmorialdo.sentinelstream.fraud_engine.repository.TransacaoAuditRepository;

import io.micrometer.core.instrument.Timer;
import tools.jackson.databind.json.JsonMapper;

@Service
public class ProcessadorTransacaoService {
	
	private Logger log = LoggerFactory.getLogger(ProcessadorTransacaoService.class);
	
	private TransacaoAuditRepository taRepository;
	private AlertaFraudeRepository afRepository;
	
	private AvaliadorFraudeService avfService;
	private KafkaTemplate<String, String> kafkaTemplate;
	private JsonMapper jsonMapper;
	
	private SentinelMetrics sentinelMetrics;
	
	public ProcessadorTransacaoService(TransacaoAuditRepository taRepository, AlertaFraudeRepository afRepository,
			AvaliadorFraudeService avfService, KafkaTemplate<String, String> kafkaTemplate, JsonMapper jsonMapper,
			SentinelMetrics sentinelMetrics) {
		super();
		this.taRepository = taRepository;
		this.afRepository = afRepository;
		this.avfService = avfService;
		this.kafkaTemplate = kafkaTemplate;
		this.jsonMapper = jsonMapper;
		this.sentinelMetrics = sentinelMetrics;
	}
	
	public void processar(TransacaoEvento evento) {

		if (evento == null) {
			throw new IllegalArgumentException("Evento inválido!");
		}

		String transacaoId = evento.transacaoId();
		String contaId = evento.contaId();
		BigDecimal valor = evento.valor();
		MeioPagamento meioPagamento = evento.meioPagamento();
		Instant ocorridaEm = evento.ocorridaEm();

		if (transacaoId == null || transacaoId.isBlank() || contaId == null || contaId.isBlank() || valor == null
				|| valor.compareTo(BigDecimal.ZERO) <= 0 || meioPagamento == null || ocorridaEm == null) {
			throw new IllegalArgumentException("Campos inválidos!");
		}

		if (taRepository.existsByTransacaoId(evento.transacaoId())) {
			log.info("Encontrou evento by transação ID! Não vai reprocessar");
			return;
		}

		Timer.Sample sample = sentinelMetrics.iniciarCronometro();
			
		try {
			
			List<TransacaoAudit> historicoJanelaRecente = taRepository.findByContaIdAndOcorridaEmBetweenOrderByOcorridaEmDesc(
					contaId, ocorridaEm.minus(Duration.ofHours(24)), ocorridaEm);
			
			Optional<TransacaoAudit> ultimaTransacao = taRepository.findTopByContaIdAndOcorridaEmBeforeOrderByOcorridaEmDesc(contaId, ocorridaEm);
			
			ContextoAvaliacao contexto = new ContextoAvaliacao(evento, historicoJanelaRecente, ultimaTransacao);
			
			ResultadoAvaliacao resultado = avfService.avaliar(contexto);
			
			TransacaoAudit audit = new TransacaoAudit(transacaoId, contaId, valor, evento.moeda(), 
					meioPagamento, evento.localizacao(), evento.detalhesPagamento(), ocorridaEm, 
					Instant.now(), resultado.score(), resultado.decisao(), resultado.regrasAcionadas());
			
			try {
				taRepository.save(audit);
			} catch (DuplicateKeyException e) {
				log.warn("Duplicate key exception!");
				
				return;
			}
			
			if (resultado.decisao() != DecisaoAntifraude.APROVADA) {
				AlertaFraude alertaFraude = new AlertaFraude(transacaoId, contaId, valor, meioPagamento, 
						resultado.score(), resultado.severidade(), resultado.regrasAcionadas(), Instant.now());
				
				afRepository.save(alertaFraude);
				
				sentinelMetrics.registrarAlertasDisparados(resultado.severidade(), resultado.regrasAcionadas());
			}
			
			if (resultado.decisao() == DecisaoAntifraude.SUSPEITA) {
				AlertaSuspeitaEvento alertaEvento = new AlertaSuspeitaEvento(transacaoId, contaId, valor, meioPagamento, 
						resultado.score(), resultado.severidade(), resultado.regrasAcionadas(), Instant.now());
				String json = jsonMapper.writeValueAsString(alertaEvento);
				kafkaTemplate.send("transacoes.suspeitas", contaId, json);
			}
			
			sentinelMetrics.registrarTransacaoProcessada(meioPagamento, resultado.decisao());
		} finally {
			sentinelMetrics.finalizarCronometro(sample);
		}
		
	}
	
}

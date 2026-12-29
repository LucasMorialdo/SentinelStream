package com.lucasmorialdo.sentinelstream.fraud_engine.service;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.AlertaFraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.StatusRevisaoAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.dto.AlertaFraudeResponse;
import com.lucasmorialdo.sentinelstream.fraud_engine.dto.RevisaoAlertaRequest;
import com.lucasmorialdo.sentinelstream.fraud_engine.exception.BadRequestException;
import com.lucasmorialdo.sentinelstream.fraud_engine.exception.ResourceNotFoundException;
import com.lucasmorialdo.sentinelstream.fraud_engine.repository.AlertaFraudeRepository;

@Service
public class AlertaService {
	
	private final AlertaFraudeRepository afRepository;
	private final MongoTemplate mongoTemplate;
	
	public AlertaService(AlertaFraudeRepository afRepository, MongoTemplate mongoTemplate) {
		super();
		this.afRepository = afRepository;
		this.mongoTemplate = mongoTemplate;
	}

	public Page<AlertaFraudeResponse> listar(StatusRevisaoAlerta statusRevisao, SeveridadeAlerta severidade, String regra, String contaId, Pageable pageable) {
		
		Query query = new Query();
		
		if (contaId != null && !contaId.isBlank()) {
			query.addCriteria(Criteria.where("contaId").is(contaId));
		}
		
		if (statusRevisao != null) {
			query.addCriteria(Criteria.where("statusRevisao").is(statusRevisao));
		}
		
		if (severidade != null) {
			query.addCriteria(Criteria.where("severidade").is(severidade));
		}
		
		if (regra != null && !regra.isBlank()) {
			query.addCriteria(Criteria.where("regrasAcionadas.codigoRegra").is(regra));
		}
		
		Pageable paginacao = pageable.getSort().isUnsorted() ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "criadoEm")) : pageable;
		
		long total = mongoTemplate.count(query, AlertaFraude.class);
		query.with(paginacao);
		List<AlertaFraude> itens = mongoTemplate.find(query, AlertaFraude.class);
		Page<AlertaFraude> pagina = new PageImpl<>(itens, paginacao, total);
		
		return pagina.map(AlertaFraudeResponse::from);
		
	}
	
	public AlertaFraudeResponse buscarPorId(String id) {
		
		AlertaFraude alerta = afRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Alerta de ID [" + id + "] não encontrado"));
		
		return AlertaFraudeResponse.from(alerta);
	}
	
	public AlertaFraudeResponse registrarRevisao(String id, RevisaoAlertaRequest request) {
		
		AlertaFraude alerta = afRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Alerta de ID [" + id + "] não encontrado"));
		
		if (request.status() == StatusRevisaoAlerta.ABERTO) {
			throw new BadRequestException("Informe CONFIRMADO_FRAUDE ou FALSO_POSITIVO");
		}
		
		alerta.registrarRevisao(request.status(), request.justificativa(), Instant.now());
		
		alerta = afRepository.save(alerta);
		
		return AlertaFraudeResponse.from(alerta);
		
	}

}

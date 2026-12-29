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

import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.dto.TransacaoAuditResponse;
import com.lucasmorialdo.sentinelstream.fraud_engine.exception.ResourceNotFoundException;
import com.lucasmorialdo.sentinelstream.fraud_engine.repository.TransacaoAuditRepository;

@Service
public class TransacaoConsultaService {

	private final TransacaoAuditRepository taRepository;
	private final MongoTemplate mongoTemplate;

	public TransacaoConsultaService(TransacaoAuditRepository taRepository, MongoTemplate mongoTemplate) {
		super();
		this.taRepository = taRepository;
		this.mongoTemplate = mongoTemplate;
	}
	
	public Page<TransacaoAuditResponse> listar(String contaId, MeioPagamento meioPagamento, DecisaoAntifraude decisao, 
			Instant inicio, Instant fim, Pageable pageable) {
		
		Query query = new Query();
		
		if (contaId != null && !contaId.isBlank()) {
			query.addCriteria(Criteria.where("contaId").is(contaId));
		}
		
		if (inicio != null || fim != null) {
			Criteria periodo = Criteria.where("ocorridaEm");
			if (inicio != null) {
				periodo.gte(inicio);
			}
			if (fim != null) {
				periodo.lte(fim);
			}
			
			query.addCriteria(periodo);
		}
		
		if (meioPagamento != null) {
			query.addCriteria(Criteria.where("meioPagamento").is(meioPagamento));
		}
		
		if (decisao != null) {
			query.addCriteria(Criteria.where("decisao").is(decisao));
		}
		
		Pageable paginacao = pageable.getSort().isUnsorted() ? PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "ocorridaEm")) : pageable;
		
		long total = mongoTemplate.count(query, TransacaoAudit.class);
		query.with(paginacao);
		List<TransacaoAudit> itens = mongoTemplate.find(query, TransacaoAudit.class);
		Page<TransacaoAudit> pagina = new PageImpl<>(itens, paginacao, total);
		
		return pagina.map(TransacaoAuditResponse::from);
		
	}
	
	public TransacaoAuditResponse buscarPorTransacaoId(String transacaoId) {
		
		TransacaoAudit transacao = taRepository.findByTransacaoId(transacaoId).orElseThrow(() -> new ResourceNotFoundException("Transação não encontrada: " + transacaoId));
		
		return TransacaoAuditResponse.from(transacao);
		
	}

}

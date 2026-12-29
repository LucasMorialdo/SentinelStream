package com.lucasmorialdo.sentinelstream.fraud_engine.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.stereotype.Service;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.AlertaFraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.dto.ResumoEstatisticasResponse;
import com.lucasmorialdo.sentinelstream.fraud_engine.dto.ResumoEstatisticasResponse.ContagemRegra;

@Service
public class EstatisticaService {

	private final MongoTemplate mongoTemplate;

	public EstatisticaService(MongoTemplate mongoTemplate) {
		super();
		this.mongoTemplate = mongoTemplate;
	}
	
	private record AgrupamentoDecisao(String decisao, long quantidade, BigDecimal volumeTotal) {}
	private record AgrupamentoStatus(String statusRevisao, long quantidade) {}
	
	public ResumoEstatisticasResponse obterResumo() {
		Aggregation aggTransacoes = Aggregation.newAggregation(
				Aggregation.group("decisao")
					.count().as("quantidade")
					.sum("valor").as("volumeTotal"),
				Aggregation.project("quantidade", "volumeTotal")
					.and("_id").as("decisao")
		);
		
		List<AgrupamentoDecisao> porDecisao = mongoTemplate.aggregate(
				aggTransacoes, 
				TransacaoAudit.class, 
				AgrupamentoDecisao.class
				).getMappedResults();
		
		Aggregation aggStatus = Aggregation.newAggregation(
				Aggregation.group("statusRevisao")
					.count().as("quantidade"),
				Aggregation.project("quantidade")
					.and("_id").as("statusRevisao")
		);
		
		List<AgrupamentoStatus> porStatus = mongoTemplate.aggregate(
				aggStatus,
				AlertaFraude.class,
				AgrupamentoStatus.class)
				.getMappedResults();
		
		Aggregation aggRegras = Aggregation.newAggregation(
				Aggregation.unwind("regrasAcionadas"),
				Aggregation.group("regrasAcionadas.codigoRegra").count().as("quantidade"),
				Aggregation.project("quantidade").and("_id").as("codigoRegra"),
				Aggregation.sort(Sort.Direction.DESC, "quantidade")
		);
		
		List<ContagemRegra> rankingRegras = mongoTemplate
				.aggregate(aggRegras, AlertaFraude.class, ContagemRegra.class)
				.getMappedResults();
		
		Map<String, Long> transacoesPorDecisao = new HashMap<>();
		long totalTransacoes = porDecisao.stream().mapToLong(AgrupamentoDecisao::quantidade).sum();
		porDecisao.stream().forEach((decisao) -> transacoesPorDecisao.put(decisao.decisao, decisao.quantidade));
		
		BigDecimal volumeFinanceiroTotal = porDecisao.stream().map(item -> item.volumeTotal != null ? item.volumeTotal() : BigDecimal.ZERO).reduce(BigDecimal.ZERO, BigDecimal::add);
		
		Map<String, Long> alertasPorStatus = new HashMap<>();
		long totalAlertas = porStatus.stream().mapToLong(AgrupamentoStatus::quantidade).sum();
		porStatus.stream().forEach((status) -> alertasPorStatus.put(status.statusRevisao, status.quantidade));
		
		return new ResumoEstatisticasResponse(
					totalTransacoes,
					volumeFinanceiroTotal,
					transacoesPorDecisao,
					totalAlertas,
					alertasPorStatus,
					rankingRegras
				);
	}
	
}

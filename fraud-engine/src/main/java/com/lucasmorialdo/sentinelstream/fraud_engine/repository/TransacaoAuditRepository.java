package com.lucasmorialdo.sentinelstream.fraud_engine.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;

public interface TransacaoAuditRepository extends MongoRepository<TransacaoAudit, String> {
	
	boolean existsByTransacaoId(String transacaoId);
	Optional<TransacaoAudit> findByTransacaoId(String transacaoId);
	List<TransacaoAudit> findByContaIdAndOcorridaEmBetweenOrderByOcorridaEmDesc(String contaId, Instant inicio, Instant fim);
	Optional<TransacaoAudit> findTopByContaIdAndOcorridaEmBeforeOrderByOcorridaEmDesc(String contaId, Instant antesDe);

}

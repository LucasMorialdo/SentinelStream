package com.lucasmorialdo.sentinelstream.fraud_engine.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.AlertaFraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.StatusRevisaoAlerta;

public interface AlertaFraudeRepository extends MongoRepository<AlertaFraude, String> {
	
	boolean existsByTransacaoId(String transacaoId);
	Optional<AlertaFraude> findByTransacaoId(String transacaoId);
	Page<AlertaFraude> findByStatusRevisaoOrderByCriadoEmDesc(StatusRevisaoAlerta statusRevisao, Pageable pageable);

}

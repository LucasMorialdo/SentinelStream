package com.lucasmorialdo.sentinelstream.fraud_engine.controller;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.dto.TransacaoAuditResponse;
import com.lucasmorialdo.sentinelstream.fraud_engine.service.TransacaoConsultaService;

@RestController
@RequestMapping("/api/v1/transacoes")
public class TransacaoController {
	
	private final TransacaoConsultaService service;

	public TransacaoController(TransacaoConsultaService service) {
		super();
		this.service = service;
	}
	
	@GetMapping
	public ResponseEntity<Page<TransacaoAuditResponse>> listar(
			@RequestParam(required = false) String contaId,
			@RequestParam(required = false) MeioPagamento meioPagamento,
			@RequestParam(required = false) DecisaoAntifraude decisao,
			@RequestParam(required = false) Instant inicio,
			@RequestParam(required = false) Instant fim,
			Pageable pageable) {
		return ResponseEntity.ok(service.listar(contaId, meioPagamento, decisao, inicio, fim, pageable));
	}
	
	@GetMapping("/{transacaoId}")
	public ResponseEntity<TransacaoAuditResponse> buscarPorTransacaoId(@PathVariable String transacaoId) {
		return ResponseEntity.ok(service.buscarPorTransacaoId(transacaoId));
		
	}

}

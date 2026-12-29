package com.lucasmorialdo.sentinelstream.fraud_engine.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.StatusRevisaoAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.dto.AlertaFraudeResponse;
import com.lucasmorialdo.sentinelstream.fraud_engine.dto.RevisaoAlertaRequest;
import com.lucasmorialdo.sentinelstream.fraud_engine.service.AlertaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/alertas")
public class AlertaController {
	
	private final AlertaService service;

	public AlertaController(AlertaService service) {
		super();
		this.service = service;
	}
	
	@GetMapping()
	public ResponseEntity<Page<AlertaFraudeResponse>> listar(
			@RequestParam(required = false) StatusRevisaoAlerta statusRevisao, 
			@RequestParam(required = false) SeveridadeAlerta severidade, 
			@RequestParam(required = false) String regra, 
			@RequestParam(required = false) String contaId,
			Pageable pageable) {
		return ResponseEntity.ok(service.listar(statusRevisao, severidade, regra, contaId, pageable));
	}
	
	@GetMapping("/{id}")
	public ResponseEntity<AlertaFraudeResponse> buscarPorId(
			@PathVariable String id) {
		return ResponseEntity.ok(service.buscarPorId(id));
	}
	
	@PatchMapping("/{id}/revisao")
	public ResponseEntity<AlertaFraudeResponse> registrarRevisao(
			@PathVariable String id,
			@Valid @RequestBody RevisaoAlertaRequest request) {
		return ResponseEntity.ok(service.registrarRevisao(id, request));
	}

}

package com.lucasmorialdo.sentinelstream.fraud_engine.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.lucasmorialdo.sentinelstream.fraud_engine.dto.ResumoEstatisticasResponse;
import com.lucasmorialdo.sentinelstream.fraud_engine.service.EstatisticaService;

@RestController
@RequestMapping("/api/v1/estatisticas")
public class EstatisticaController {
	
	private final EstatisticaService service;

	public EstatisticaController(EstatisticaService service) {
		super();
		this.service = service;
	}
	
	@GetMapping("/resumo")
	public ResponseEntity<ResumoEstatisticasResponse> obterResumo() {
		return ResponseEntity.ok(service.obterResumo());
	}

}

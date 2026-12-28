package com.lucasmorialdo.sentinelstream.simulator.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lucasmorialdo.sentinelstream.simulator.service.SimuladorService;

@RestController
@RequestMapping("/api/v1/simulacao")
public class SimuladorController {
	
	private final SimuladorService service;

	public SimuladorController(SimuladorService service) {
		super();
		this.service = service;
	}
	
	@PostMapping("/normal")
	public ResponseEntity<String> normal() {
		service.gerarTransacaoNormal();
		
		return ResponseEntity.accepted().body("Transação normal enviada para o Kafka.");
	}
	
	@PostMapping("/rajada")
	public ResponseEntity<String> rajada(
			@RequestParam(defaultValue = "conta-rajada") String contaId, 
			@RequestParam(defaultValue = "6") int quantidade) {
		
		service.simularRajada(contaId, quantidade);
		
		return ResponseEntity.accepted().body("Rajada de [" + quantidade + "] transações enviada para a conta [" + contaId + "]");
		
	}
	
	@PostMapping("/valor-atipico")
	public ResponseEntity<String> valorAtipico(
			@RequestParam(defaultValue = "conta-valor") String contaId){
		
		service.simularValorAtipico(contaId);
		
		return ResponseEntity.accepted().body("Transação de valor atípico enviada para a conta [" + contaId + "]");
				
	}
	
	@PostMapping("/viagem-impossivel")
	public ResponseEntity<String> viagemImpossivel(
			@RequestParam(defaultValue = "conta-viagem") String contaId
			) {
		
		service.simularViagemImpossivel(contaId);
		
		return ResponseEntity.accepted().body("Cenário de viagem impossível enviado para a conta [" + contaId + "]");
		
	}
	
	@PostMapping("/corrompido")
	public ResponseEntity<String> corrompido(
			@RequestParam(defaultValue = "conta-erro") String contaId) {
		
		service.simularPayloadCorrompido(contaId);
		
		return ResponseEntity.accepted().body("Payload corrompido enviado para a conta [" + contaId + "]");
		
	}
	
	@PostMapping("/carga")
	public ResponseEntity<String> carga(
			@RequestParam(defaultValue = "100") int quantidade) {
		
		service.simularCarga(quantidade);
		
		return ResponseEntity.accepted().body("Lote de [" + quantidade + "] transações enviado para o Kafka.");
		
	}
	
	@PostMapping("/fluxo/iniciar")
	public ResponseEntity<String> iniciar() {
		
		service.iniciarFluxo();
		
		return ResponseEntity.ok("Fluxo contínuo iniciado.");
		
	}
	
	@PostMapping("/fluxo/parar")
	public ResponseEntity<String> parar() {
		
		service.pararFluxo();
		
		return ResponseEntity.ok("Fluxo contínuo parado.");
		
	}

}

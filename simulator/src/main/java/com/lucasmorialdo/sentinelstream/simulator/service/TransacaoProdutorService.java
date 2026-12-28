package com.lucasmorialdo.sentinelstream.simulator.service;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.lucasmorialdo.sentinelstream.simulator.model.TransacaoEventoDto;

import tools.jackson.databind.json.JsonMapper;

@Service
public class TransacaoProdutorService {

	private final KafkaTemplate<String, String> kafkaTemplate;
	private final JsonMapper jsonMapper;

	public TransacaoProdutorService(KafkaTemplate<String, String> kafkaTemplate, JsonMapper jsonMapper) {
		super();
		this.kafkaTemplate = kafkaTemplate;
		this.jsonMapper = jsonMapper;
	}
	
	public void enviarTransacao(TransacaoEventoDto evento) {
		
		if (evento == null) {
			return;
		}
		
		String json = jsonMapper.writeValueAsString(evento);
		
		kafkaTemplate.send("transacoes.recebidas", evento.contaId(), json);
		
	}
	
	public void enviarPayloadCorrompido(String contaId) {
		
		kafkaTemplate.send("transacoes.recebidas", contaId, "{\"transacaoId\": \"corrompido\", jsonInvalido}");
		
	}
	
}

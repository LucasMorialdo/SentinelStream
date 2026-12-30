package com.lucasmorialdo.sentinelstream.fraud_engine.messaging;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.TransacaoEvento;
import com.lucasmorialdo.sentinelstream.fraud_engine.service.ProcessadorTransacaoService;

import tools.jackson.databind.json.JsonMapper;

@Component
public class TransacaoKafkaConsumer {

	private static final Logger log = LoggerFactory.getLogger(TransacaoKafkaConsumer.class);

	private JsonMapper jsonMapper;
	private ProcessadorTransacaoService ptService;

	public TransacaoKafkaConsumer(JsonMapper jsonMapper, ProcessadorTransacaoService ptService) {
		super();
		this.jsonMapper = jsonMapper;
		this.ptService = ptService;
	}

	@KafkaListener(topics = "transacoes.recebidas", groupId = "${spring.kafka.consumer.group-id}")
	public void consumir(ConsumerRecord<String, String> record) {
		
		log.info("Recebida mensagem | particao = {} | offset={} | chave={}", record.partition(), record.offset(), record.key());

		TransacaoEvento evento = jsonMapper.readValue(record.value(), TransacaoEvento.class);
		
		ptService.processar(evento);

	}

}

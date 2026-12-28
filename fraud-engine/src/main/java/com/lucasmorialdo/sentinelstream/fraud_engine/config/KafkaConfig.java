package com.lucasmorialdo.sentinelstream.fraud_engine.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

import tools.jackson.core.JacksonException;

@Configuration
public class KafkaConfig {
	
	@Bean
	public NewTopic transacoesRecebidasTopic() {
		return TopicBuilder.name("transacoes.recebidas")
				.partitions(6)
				.replicas(1)
				.build();
	}
	
	@Bean
	public NewTopic transacoesSuspeitasTopic() {
		return TopicBuilder.name("transacoes.suspeitas")
				.partitions(3)
				.replicas(1)
				.build();
	}
	
	@Bean
	public NewTopic transacoesRecebidasDltTopic() {
		return TopicBuilder.name("transacoes.recebidas.dlt")
				.partitions(6)
				.replicas(1)
				.build();
	}
	
	@Bean
	public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate) {
		
		DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
					kafkaTemplate, 
					(record, _) -> new TopicPartition(record.topic() + ".dlt", record.partition())
				);
		
		ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(3);
		backOff.setInitialInterval(1000L);
		backOff.setMultiplier(2.0);
		backOff.setMaxInterval(10000L);
		
		DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);
		errorHandler.addNotRetryableExceptions(JacksonException.class, IllegalArgumentException.class);
		
		return errorHandler;
		
	}

}

package com.lucasmorialdo.sentinelstream.fraud_engine.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadBoleto;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadCartao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadPix;

@Configuration
public class MongoConfig {
	
	public MongoConfig(MongoMappingContext mappingContext) {
		mappingContext.getPersistentEntity(PayloadPix.class);
		mappingContext.getPersistentEntity(PayloadCartao.class);
		mappingContext.getPersistentEntity(PayloadBoleto.class);
	}

}

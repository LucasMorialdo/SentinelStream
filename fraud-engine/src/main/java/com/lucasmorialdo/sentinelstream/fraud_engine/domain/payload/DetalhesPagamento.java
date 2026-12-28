package com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "tipo")
@JsonSubTypes({
	@JsonSubTypes.Type(value = PayloadPix.class, name = "PIX"),
	@JsonSubTypes.Type(value = PayloadCartao.class, name = "CARTAO"),
	@JsonSubTypes.Type(value = PayloadBoleto.class, name = "BOLETO")
})
public sealed interface DetalhesPagamento permits PayloadPix, PayloadCartao, PayloadBoleto {
	
	MeioPagamento meioPagamento();
	
}

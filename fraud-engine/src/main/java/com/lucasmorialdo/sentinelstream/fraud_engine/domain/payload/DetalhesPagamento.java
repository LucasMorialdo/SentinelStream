package com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;

public sealed interface DetalhesPagamento permits PayloadPix, PayloadCartao, PayloadBoleto {
	
	MeioPagamento meioPagamento();
	
}

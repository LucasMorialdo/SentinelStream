package com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload;

import org.springframework.data.annotation.Persistent;
import org.springframework.data.annotation.TypeAlias;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;

@Persistent
@TypeAlias("cartao")
public record PayloadCartao(
			String ultimos4Digitos,
			String bandeira,
			String modalidade,
			String mcc,
			boolean presencial
		) implements DetalhesPagamento {

	@Override
	public MeioPagamento meioPagamento() {
		return MeioPagamento.CARTAO;
	}

}

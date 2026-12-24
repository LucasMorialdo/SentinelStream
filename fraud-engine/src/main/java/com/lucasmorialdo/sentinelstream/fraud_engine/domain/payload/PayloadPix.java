package com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload;

import org.springframework.data.annotation.Persistent;
import org.springframework.data.annotation.TypeAlias;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;

@Persistent
@TypeAlias("pix")
public record PayloadPix(
			String chavePix,
			String tipoChave,
			String instituicaoDestino
		) implements DetalhesPagamento{

	@Override
	public MeioPagamento meioPagamento() {
		return MeioPagamento.PIX;
	}

}

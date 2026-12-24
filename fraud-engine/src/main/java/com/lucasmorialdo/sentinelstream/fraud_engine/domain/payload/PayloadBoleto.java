package com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload;

import java.time.LocalDate;

import org.springframework.data.annotation.Persistent;
import org.springframework.data.annotation.TypeAlias;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;

@Persistent
@TypeAlias("boleto")
public record PayloadBoleto(
			String codigoBarras,
			String bancoEmissor,
			LocalDate dataVencimento
		) implements DetalhesPagamento {

	@Override
	public MeioPagamento meioPagamento() {
		return MeioPagamento.BOLETO;
	}

}

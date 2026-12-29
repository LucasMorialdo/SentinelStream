package com.lucasmorialdo.sentinelstream.fraud_engine.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record ResumoEstatisticasResponse(
			long totalTransacoes,
			BigDecimal volumeFinanceiroTotal,
			Map<String, Long> transacoesPorDecisao,
			long totalAlertas,
			Map<String, Long> alertasPorStatus,
			List<ContagemRegra> rankingRegras
		) {

	public record ContagemRegra(String codigoRegra, long quantidade) {}
}

package com.lucasmorialdo.sentinelstream.fraud_engine.engine.rule;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.TransacaoEvento;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.ContextoAvaliacao;

@Component
public class ValorAtipicoRule implements RegraAntifraude {
	
	private static final String CODIGO = "VALOR_ATIPICO";
	private static final int PONTUACAO = 35;
	private static final BigDecimal TETO_PIX = new BigDecimal("5000.00");
	private static final BigDecimal TETO_CARTAO = new BigDecimal("10000.00");
	private static final BigDecimal TETO_BOLETO = new BigDecimal("15000.00");
	private static final BigDecimal PISO_MEDIA = new BigDecimal("500.00");
	private static final int MINIMO_HISTORICO = 3;
	private static final int MULTIPLICADOR = 5;
	
	@Override
	public Optional<RegraAcionada> avaliar(ContextoAvaliacao contexto) {
		
		TransacaoEvento atual = contexto.transacaoAtual();
		List<TransacaoAudit> historico = contexto.historicoJanelaRecente();
		String motivo = "";
		
		BigDecimal teto = switch(atual.meioPagamento()) {
			case MeioPagamento.PIX -> TETO_PIX;
			case MeioPagamento.CARTAO -> TETO_CARTAO;
			case MeioPagamento.BOLETO -> TETO_BOLETO;
		};
		
		if (atual.valor().compareTo(teto) > 0) {
			
			motivo = "Valor acima do teto permitido!";
			
			return Optional.of(new RegraAcionada(CODIGO, PONTUACAO, motivo));
		}
		
		if (historico.size() >= MINIMO_HISTORICO && atual.valor().compareTo(PISO_MEDIA) >= 0) {
			BigDecimal soma = historico.stream().map(TransacaoAudit::getValor).reduce(BigDecimal.ZERO,  BigDecimal::add);
			
			BigDecimal media = soma.divide(BigDecimal.valueOf(historico.size()), 2, RoundingMode.HALF_UP);
			
			BigDecimal limite = media.multiply(BigDecimal.valueOf(MULTIPLICADOR));
			
			if (atual.valor().compareTo(limite) > 0) {
				
				motivo = "Valor acima de 5x a média recente da conta!";
				
				return Optional.of(new RegraAcionada(CODIGO, PONTUACAO, motivo));
			}
		}
		
		return Optional.empty();
		
	}

}

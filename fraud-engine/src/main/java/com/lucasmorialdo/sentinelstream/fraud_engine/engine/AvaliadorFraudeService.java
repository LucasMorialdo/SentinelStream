package com.lucasmorialdo.sentinelstream.fraud_engine.engine;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.rule.RegraAntifraude;

@Service
public class AvaliadorFraudeService {

	private final List<RegraAntifraude> regras;
	
	public AvaliadorFraudeService(List<RegraAntifraude> regras) {
		this.regras = regras;
	}

	public List<RegraAntifraude> getRegras() {
		return regras;
	}
	
	public ResultadoAvaliacao avaliar(ContextoAvaliacao contexto) {
		List<RegraAcionada> acionadas = this.regras.stream().map(regra -> regra.avaliar(contexto)).flatMap(Optional::stream).toList();
		
		int soma = acionadas.stream().mapToInt(RegraAcionada::pontuacao).sum();
		
		int score = Math.min(100, soma);
		
		DecisaoAntifraude decisao;
		SeveridadeAlerta severidade;
		
		if (score < 30) {
			decisao = DecisaoAntifraude.APROVADA;
			severidade = null;
		} else if (score < 70) {
			decisao = DecisaoAntifraude.REVISAO;
			severidade = SeveridadeAlerta.MEDIA;
		} else if (score < 90) {
			decisao = DecisaoAntifraude.SUSPEITA;
			severidade = SeveridadeAlerta.ALTA;
		} else {
			decisao = DecisaoAntifraude.SUSPEITA;
			severidade = SeveridadeAlerta.CRITICA;
		}
		
		ResultadoAvaliacao resultado = new ResultadoAvaliacao(score, decisao, severidade, acionadas);
		
		return resultado;
		
	}

}

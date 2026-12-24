package com.lucasmorialdo.sentinelstream.fraud_engine.engine.rule;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.lucasmorialdo.sentinelstream.fraud_engine.document.TransacaoAudit;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.Localizacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.TransacaoEvento;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.ContextoAvaliacao;

@Component
public class GeolocalizacaoImpossivelRule implements RegraAntifraude {
	
	private static final String CODIGO = "GEOLOCALIZACAO_IMPOSSIVEL";
	private static final int PONTUACAO = 60;
	private static final double DISTANCIA_MINIMA = 50.00;
	private static final double VELOCIDADE_MEDIA_AVIAO = 900.00;
	
	private double calcularDistanciaKm(Localizacao origem, Localizacao destino) {
		
		final double raioTerraKm = 6371.0;
		double dLat = Math.toRadians(destino.latitude() - origem.latitude());
		double dLon = Math.toRadians(destino.longitude() - origem.longitude());
		double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(origem.latitude())) * Math.cos(Math.toRadians(destino.latitude())) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
		
		double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
		
		return raioTerraKm * c;
		
	}
	
	@Override
	public Optional<RegraAcionada> avaliar(ContextoAvaliacao contexto) {

		TransacaoEvento atual = contexto.transacaoAtual();
		Optional<TransacaoAudit> ultimaTransacao = contexto.ultimaTransacao();
		
		String motivo = "";
		
		if (ultimaTransacao.isEmpty()) {
			return Optional.empty();
		}
		
		TransacaoAudit transacaoAnterior = ultimaTransacao.get();
		
		Localizacao origem = transacaoAnterior.getLocalizacao();
		Localizacao destino = atual.localizacao();
		
		if (origem == null || destino == null) {
			return Optional.empty();
		}
		
		double distanciaKm = calcularDistanciaKm(origem, destino);
		
		if (distanciaKm < DISTANCIA_MINIMA) {
			return Optional.empty();
		}
		
		long segundos = Duration.between(transacaoAnterior.getOcorridaEm(), atual.ocorridaEm()).getSeconds();
		
		if (segundos <= 0) {
			motivo = "Duas transações ocorrendo ao mesmo tempo!";
			return Optional.of(new RegraAcionada(CODIGO, PONTUACAO, motivo));
		}
		
		double velocidadeKmh = distanciaKm / (segundos / 3600.0);
		
		if (velocidadeKmh > VELOCIDADE_MEDIA_AVIAO) {
			motivo = "Duas transações ocorrendo em localizações diferentes em um intervalo de tempo impossível dado o deslocamento";
			return Optional.of(new RegraAcionada(CODIGO, PONTUACAO, motivo));
		}
		
		return Optional.empty();
		
	}
	
}

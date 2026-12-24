package com.lucasmorialdo.sentinelstream.fraud_engine.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.AvaliadorFraudeService;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.ResultadoAvaliacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.engine.rule.RegraAntifraude;

public class AvaliadorFraudeServiceTest {
	
	@Test
	void deveLimitarScoreEm100EClassificarComoCritica() {
		
		RegraAntifraude regra1 = ctx -> Optional.of(new RegraAcionada("R1", 45, "motivo1"));
		RegraAntifraude regra2 = ctx -> Optional.of(new RegraAcionada("R2", 60, "motivo2"));
		
		AvaliadorFraudeService service = new AvaliadorFraudeService(List.of(regra1, regra2));
		
		ResultadoAvaliacao resultado = service.avaliar(null);
		
		assertEquals(100, resultado.score());
		assertEquals(DecisaoAntifraude.SUSPEITA, resultado.decisao());
		assertEquals(SeveridadeAlerta.CRITICA, resultado.severidade());
		assertEquals(2, resultado.regrasAcionadas().size());
		
	}
	
	@Test
	void nenhumaRegraAcionada() {
		
		AvaliadorFraudeService service = new AvaliadorFraudeService(List.of(ctx -> Optional.empty()));
		
		ResultadoAvaliacao resultado = service.avaliar(null);
		
		assertEquals(0, resultado.score());
		assertEquals(DecisaoAntifraude.APROVADA, resultado.decisao());
		assertEquals(null, resultado.severidade());
		assertEquals(0, resultado.regrasAcionadas().size());
	}
	
	@Test
	void umaRegraAbaixo100() {
		
		RegraAntifraude regra1 = ctx -> Optional.of(new RegraAcionada("R1", 45, "motivo1"));
		
		AvaliadorFraudeService service = new AvaliadorFraudeService(List.of(regra1));
		
		ResultadoAvaliacao resultado = service.avaliar(null);
		
		assertEquals(45, resultado.score());
		assertEquals(DecisaoAntifraude.REVISAO, resultado.decisao());
		assertEquals(SeveridadeAlerta.MEDIA, resultado.severidade());
		assertEquals(1, resultado.regrasAcionadas().size());
		
	}
	
	@Test
	void duasRegrasAbaixo100() {
		
		RegraAntifraude regra1 = ctx -> Optional.of(new RegraAcionada("R1", 35, "motivo1"));
		RegraAntifraude regra2 = ctx -> Optional.of(new RegraAcionada("R2", 45, "motivo2"));
		
		AvaliadorFraudeService service = new AvaliadorFraudeService(List.of(regra1, regra2));
		
		ResultadoAvaliacao resultado = service.avaliar(null);
		
		assertEquals(80, resultado.score());
		assertEquals(DecisaoAntifraude.SUSPEITA, resultado.decisao());
		assertEquals(SeveridadeAlerta.ALTA, resultado.severidade());
		assertEquals(2, resultado.regrasAcionadas().size());
		
	}

}

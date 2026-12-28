package com.lucasmorialdo.sentinelstream.simulator.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.lucasmorialdo.sentinelstream.simulator.model.LocalizacaoDto;
import com.lucasmorialdo.sentinelstream.simulator.model.TransacaoEventoDto;

@Service
public class SimuladorService {
	
	private final AtomicBoolean fluxoAtivo = new AtomicBoolean(false);
	private final TransacaoProdutorService service;
	
	private static final List<String> MEIOS = List.of("PIX", "CARTAO", "BOLETO");
	private static final List<String> BANCOS = List.of("Nubank", "Itau", "Bradesco", "Inter", "Caixa");
	private static final List<String> BANDEIRAS = List.of("VISA", "MASTERCARD", "ELO");
	
	private static final List<LocalizacaoDto> CIDADES = List.of(
				new LocalizacaoDto(-23.5505, -46.6333, "São Paulo", "BR"),
				new LocalizacaoDto(-22.9068, -43.1729, "Rio de Janeiro", "BR"),
				new LocalizacaoDto(-19.9167, -43.9345, "Belo Horizonte", "BR"),
				new LocalizacaoDto(-25.4284, -49.2733, "Curitiba", "BR"),
				new LocalizacaoDto(-3.1190, -60.0217, "Manaus", "BR")
			);
	
	public SimuladorService(TransacaoProdutorService service) {
		super();
		this.service = service;
	}
	
	private String sortear(List<String> opcoes) {
		return opcoes.get(ThreadLocalRandom.current().nextInt(opcoes.size()));
	}
	
	private LocalizacaoDto cidadeBaseDaConta(String contaId) {
		int idx = Math.floorMod(contaId.hashCode(), CIDADES.size());
		
		return CIDADES.get(idx);
	}
	
	private BigDecimal aleatorizarValor() {
		int centavos = ThreadLocalRandom.current().nextInt(15000, 40001);
		BigDecimal valor = BigDecimal.valueOf(centavos, 2);
		
		return valor;
	}
	
	private BigDecimal aleatorizarValorAtipico() {
		int centavos = ThreadLocalRandom.current().nextInt(600000, 1500000);
		BigDecimal valor = BigDecimal.valueOf(centavos, 2);
		
		return valor;
	}
	
	private String aleatorizarConta() {
		int num = ThreadLocalRandom.current().nextInt(1, 21);
		String contaId = String.format("conta-%03d", num);
		
		return contaId;
	}
	
	private Map<String, Object> criarDetalhes(String meio, String contaId) {
		
		return switch(meio) {
			case "PIX" -> Map.of("tipo", "PIX", 
					"chavePix", contaId + "@email.com", 
					"tipoChave", "email", 
					"instituicaoDestino", sortear(BANCOS));
			case "CARTAO" -> Map.of("tipo", "CARTAO", 
					"ultimos4Digitos", String.valueOf(ThreadLocalRandom.current().nextInt(1000, 10000)), 
					"bandeira", sortear(BANDEIRAS), 
					"modalidade", ThreadLocalRandom.current().nextBoolean() ? "CREDITO" : "DEBITO", 
					"mcc", "5411", 
					"presencial", ThreadLocalRandom.current().nextBoolean());
			case "BOLETO" -> Map.of("tipo", "BOLETO", 
					"codigoBarras", "34191." + ThreadLocalRandom.current().nextInt(10000, 99999), 
					"bancoEmissor", sortear(BANCOS), 
					"dataVencimento", LocalDate.now().plusDays(5).toString());
			default -> throw new IllegalArgumentException("Meio invalido: " + meio);
		};
		
	}
	
	public void iniciarFluxo() {
		fluxoAtivo.set(true);
	}
	
	public void pararFluxo() {
		fluxoAtivo.set(false);
	}
	
	@Scheduled(fixedRateString = "${simulator.scheduler.interval-ms:2000}")
	public void executarFluxoContinuo() {
		if (fluxoAtivo.get()) {
			gerarTransacaoNormal();
		}
	}

	public void gerarTransacaoNormal() {
		
		String uuid = UUID.randomUUID().toString();
		String contaId = aleatorizarConta();
		BigDecimal valor = aleatorizarValor();
		String moeda = "BRL";
		String meioPagamento = sortear(MEIOS);
		LocalizacaoDto localizacao = cidadeBaseDaConta(contaId);
		Map<String, Object> detalhes = criarDetalhes(meioPagamento, contaId);
		Instant ocorridaEm = Instant.now();
		
		TransacaoEventoDto evento = new TransacaoEventoDto(uuid, contaId, valor, moeda, meioPagamento, localizacao, detalhes, ocorridaEm);
		
		service.enviarTransacao(evento);
	}
	
	public void simularRajada(String contaId, int quantidade) {
		
		for (int i = 0; i < quantidade; i++) {
			String uuid = UUID.randomUUID().toString();
			BigDecimal valor = aleatorizarValor();
			String moeda = "BRL";
			String meioPagamento = sortear(MEIOS);
			LocalizacaoDto localizacao = cidadeBaseDaConta(contaId);
			Map<String, Object> detalhes = criarDetalhes(meioPagamento, contaId);
			Instant ocorridaEm = Instant.now();
			
			TransacaoEventoDto evento = new TransacaoEventoDto(uuid, contaId, valor, moeda, meioPagamento, localizacao, detalhes, ocorridaEm);
			
			service.enviarTransacao(evento);
		}
		
	}
	
	public void simularValorAtipico(String contaId) {
		
		String uuid = UUID.randomUUID().toString();
		BigDecimal valor = aleatorizarValorAtipico();
		String moeda = "BRL";
		String meioPagamento = MEIOS.get(0);
		LocalizacaoDto localizacao = cidadeBaseDaConta(contaId);
		Map<String, Object> detalhes = criarDetalhes(meioPagamento, contaId);
		Instant ocorridaEm = Instant.now();
		
		TransacaoEventoDto evento = new TransacaoEventoDto(uuid, contaId, valor, moeda, meioPagamento, localizacao, detalhes, ocorridaEm);
		
		service.enviarTransacao(evento);
		
	}
	
	public void simularViagemImpossivel(String contaId) {
		
		String uuid = UUID.randomUUID().toString();
		BigDecimal valor = aleatorizarValor();
		String moeda = "BRL";
		String meioPagamento = sortear(MEIOS);
		LocalizacaoDto localizacao = CIDADES.get(0);
		Map<String, Object> detalhes = criarDetalhes(meioPagamento, contaId);
		Instant ocorridaEm = Instant.now().minusSeconds(120);
		
		TransacaoEventoDto evento = new TransacaoEventoDto(uuid, contaId, valor, moeda, meioPagamento, localizacao, detalhes, ocorridaEm);
		
		service.enviarTransacao(evento);
		
		uuid = UUID.randomUUID().toString();
		valor = aleatorizarValorAtipico();
		meioPagamento = MEIOS.get(0);
		localizacao = CIDADES.get(4);
		detalhes = criarDetalhes(meioPagamento, contaId);
		ocorridaEm = Instant.now();
		
		TransacaoEventoDto eventoSuspeito = new TransacaoEventoDto(uuid, contaId, valor, moeda, meioPagamento, localizacao, detalhes, ocorridaEm);
		
		service.enviarTransacao(eventoSuspeito);
		
	}
	
	public void simularPayloadCorrompido(String contaId) {
		
		service.enviarPayloadCorrompido(contaId);
		
	}
	
	public void simularCarga(int quantidade) {
		
		for (int i = 0; i < quantidade; i++) {
			
			String uuid = UUID.randomUUID().toString();
			String contaId = aleatorizarConta();
			BigDecimal valor = aleatorizarValor();
			String moeda = "BRL";
			String meioPagamento = sortear(MEIOS);
			LocalizacaoDto localizacao = cidadeBaseDaConta(contaId);
			Map<String, Object> detalhes = criarDetalhes(meioPagamento, contaId);
			Instant ocorridaEm = Instant.now();
			
			if (ThreadLocalRandom.current().nextInt(10) == 0) {
				
				valor = aleatorizarValorAtipico();
				meioPagamento = MEIOS.get(0);
				detalhes = criarDetalhes(meioPagamento, contaId);
				
			}
			
			TransacaoEventoDto evento = new TransacaoEventoDto(uuid, contaId, valor, moeda, meioPagamento, localizacao, detalhes, ocorridaEm);
			
			service.enviarTransacao(evento);
			
		}
	}

}

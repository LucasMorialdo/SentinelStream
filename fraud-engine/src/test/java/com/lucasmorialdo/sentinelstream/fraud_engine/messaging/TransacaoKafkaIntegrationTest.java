package com.lucasmorialdo.sentinelstream.fraud_engine.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.AlertaSuspeitaEvento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.Localizacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.TransacaoEvento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.DetalhesPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadBoleto;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadCartao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.PayloadPix;
import com.lucasmorialdo.sentinelstream.fraud_engine.repository.AlertaFraudeRepository;
import com.lucasmorialdo.sentinelstream.fraud_engine.repository.TransacaoAuditRepository;

import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = { 
		"spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
		"spring.kafka.consumer.group-id=fraud-engine-test-group" })
@EmbeddedKafka(partitions = 6, topics = {"transacoes.recebidas", "transacoes.suspeitas", "transacoes.recebidas.dlt"})
@DirtiesContext
public class TransacaoKafkaIntegrationTest {

	@Autowired
	private KafkaTemplate<String, String> kafkaTemplate;
	@Autowired
	private EmbeddedKafkaBroker embeddedKafka;
	@Autowired
	private TransacaoAuditRepository transacaoAuditRepository;
	@Autowired
	private AlertaFraudeRepository alertaFraudeRepository;
	@Autowired
	private JsonMapper jsonMapper;

	private static final List<String> BANCOS = List.of("Nubank", "Itau", "Bradesco", "Inter", "Caixa");
	private static final List<String> BANDEIRAS = List.of("VISA", "MASTERCARD", "ELO");
	
	private static final List<Localizacao> CIDADES = List.of(
				new Localizacao(-23.5505, -46.6333, "São Paulo", "BR"),
				new Localizacao(-22.9068, -43.1729, "Rio de Janeiro", "BR"),
				new Localizacao(-19.9167, -43.9345, "Belo Horizonte", "BR"),
				new Localizacao(-25.4284, -49.2733, "Curitiba", "BR"),
				new Localizacao(-3.1190, -60.0217, "Manaus", "BR")
			);

	private void aguardarAte(BooleanSupplier condicao) throws InterruptedException {
		long limite = System.currentTimeMillis() + 10_000;
		while (!condicao.getAsBoolean()) {
			if (System.currentTimeMillis() > limite) {
				fail("Timeout aguardando condição assíncrona");
			}
			Thread.sleep(100);
		}
	}

	private DetalhesPagamento criarDetalhes(MeioPagamento meio, String contaId) {

		return switch (meio) {
		case MeioPagamento.PIX -> new PayloadPix(contaId + "@email.com", "email", BANCOS.get(0));
		case MeioPagamento.CARTAO -> new PayloadCartao("9999", BANDEIRAS.get(0), "CREDITO", "5411", true);
		case MeioPagamento.BOLETO ->
			new PayloadBoleto("34191." + String.valueOf(99999), BANCOS.get(0), LocalDate.now().plusDays(5));
		default -> throw new IllegalArgumentException("Meio invalido: " + meio);
		};

	}
	
	private TransacaoEvento eventoValido(String transacaoId, String contaId, BigDecimal valor) {
		
		String moeda = "BRL";
		MeioPagamento meioPagamento = MeioPagamento.PIX;
		Localizacao localizacao = CIDADES.get(0);
		DetalhesPagamento detalhes = criarDetalhes(meioPagamento, contaId);
		Instant ocorridaEm = Instant.now();
		
		return new TransacaoEvento(transacaoId, contaId, valor, moeda, meioPagamento, localizacao, detalhes, ocorridaEm);
		
	}
	
	private TransacaoEvento eventoValido(String transacaoId, String contaId, BigDecimal valor, Instant ocorridaEm) {
		
		String moeda = "BRL";
		MeioPagamento meioPagamento = MeioPagamento.PIX;
		Localizacao localizacao = CIDADES.get(0);
		DetalhesPagamento detalhes = criarDetalhes(meioPagamento, contaId);
		
		return new TransacaoEvento(transacaoId, contaId, valor, moeda, meioPagamento, localizacao, detalhes, ocorridaEm);
		
	}
	
	private TransacaoEvento eventoValido(String transacaoId, String contaId, BigDecimal valor, Localizacao localizacao, Instant ocorridaEm) {
		
		String moeda = "BRL";
		MeioPagamento meioPagamento = MeioPagamento.PIX;
		DetalhesPagamento detalhes = criarDetalhes(meioPagamento, contaId);
		
		return new TransacaoEvento(transacaoId, contaId, valor, moeda, meioPagamento, localizacao, detalhes, ocorridaEm);
		
	}
	
	private Consumer<String, String> criarConsumidor(String topico, String groupId) {
		Map<String, Object> props = KafkaTestUtils.consumerProps(embeddedKafka, groupId, true);
		props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
		Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(),
				new StringDeserializer()).createConsumer();
		embeddedKafka.consumeFromAnEmbeddedTopic(consumer, topico);
		
		return consumer;
	}
	
	@BeforeEach
	@AfterEach
	void limparBanco() {
		transacaoAuditRepository.deleteAll();
		alertaFraudeRepository.deleteAll();
	}

	@Test
	void deveEncaminharPayloadCorrompidoParaDlt() {

		try(Consumer<String, String> dltConsumer = criarConsumidor("transacoes.recebidas.dlt", "dlt-test-group")) {
			kafkaTemplate.send("transacoes.recebidas", "conta-erro", "{json_invalido}");

			ConsumerRecord<String, String> dltRecord = KafkaTestUtils.getSingleRecord(dltConsumer,
					"transacoes.recebidas.dlt", Duration.ofSeconds(10));

			assertEquals("conta-erro", dltRecord.key());
			assertEquals("{json_invalido}", dltRecord.value());
		}

	}

	@Test
	void deveConsumirTransacaoValidaEIgnorarDuplicada() throws InterruptedException {
		
		String contaIdPadrao = "conta-1";
		
		TransacaoEvento evento1 = eventoValido("tx-kafka-1", contaIdPadrao, new BigDecimal("150.00"));
		String jsonEvento1 = jsonMapper.writeValueAsString(evento1);
		
		TransacaoEvento evento2 = eventoValido("tx-kafka-2", contaIdPadrao, new BigDecimal("100.00"));
		String jsonEvento2 = jsonMapper.writeValueAsString(evento2);
		
		kafkaTemplate.send("transacoes.recebidas", contaIdPadrao, jsonEvento1);
		kafkaTemplate.send("transacoes.recebidas", contaIdPadrao, jsonEvento1);
		kafkaTemplate.send("transacoes.recebidas", contaIdPadrao, jsonEvento2);
		
		aguardarAte(() -> transacaoAuditRepository.existsByTransacaoId("tx-kafka-2"));
		
		assertEquals(2, transacaoAuditRepository.count());
		
	}

	@Test
	void devePublicarAlertaEmTransacoesSuspeitas() {
		
		try(Consumer<String, String> consumer = criarConsumidor("transacoes.suspeitas", "suspeitas-test-group")) {
			
			String contaIdViagem = "conta-viagem";
			
			TransacaoEvento eventoNormal = eventoValido("tx-sp", contaIdViagem, new BigDecimal("100.00"), Instant.now().minusSeconds(120));
			String jsonNormal = jsonMapper.writeValueAsString(eventoNormal);
			
			kafkaTemplate.send("transacoes.recebidas", eventoNormal.contaId(), jsonNormal);
			
			TransacaoEvento eventoSuspeito = eventoValido("tx-manaus", contaIdViagem, new BigDecimal("8000.00"), CIDADES.get(4), Instant.now());
			String jsonSuspeito = jsonMapper.writeValueAsString(eventoSuspeito);
			
			kafkaTemplate.send("transacoes.recebidas", eventoSuspeito.contaId(), jsonSuspeito);
			
			ConsumerRecord<String, String> record = KafkaTestUtils.getSingleRecord(consumer, "transacoes.suspeitas", Duration.ofSeconds(10));
			
			AlertaSuspeitaEvento alerta = jsonMapper.readValue(record.value(), AlertaSuspeitaEvento.class);
			
			assertEquals("tx-manaus", alerta.transacaoId());
			assertEquals(95, alerta.score());
			assertEquals(SeveridadeAlerta.CRITICA, alerta.severidade());
			assertTrue(alertaFraudeRepository.existsByTransacaoId("tx-manaus"));
			
		}

	}

}

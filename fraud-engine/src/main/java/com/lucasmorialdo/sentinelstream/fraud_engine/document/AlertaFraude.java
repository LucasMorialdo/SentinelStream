package com.lucasmorialdo.sentinelstream.fraud_engine.document;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.PersistenceCreator;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.SeveridadeAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.StatusRevisaoAlerta;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;

@Document(collection = "alertas_fraude")
@CompoundIndex(name = "idx_status_criado_em", def = "{'statusRevisao': 1, 'criadoEm': -1}")
public class AlertaFraude {

	@Id
	private String id;
	@Indexed(unique = true)
	private String transacaoId;
	@Indexed
	private String contaId;
	@Field(targetType = FieldType.DECIMAL128)
	private BigDecimal valor;
	private MeioPagamento meioPagamento;
	private int score;
	private SeveridadeAlerta severidade;
	private List<RegraAcionada> regrasAcionadas;
	private StatusRevisaoAlerta statusRevisao = StatusRevisaoAlerta.ABERTO;
	private String justificativaRevisao;
	private Instant criadoEm;
	private Instant revisadoEm;

	protected AlertaFraude() {
	}

	@PersistenceCreator
	public AlertaFraude(String id, String transacaoId, String contaId, BigDecimal valor, MeioPagamento meioPagamento,
			int score, SeveridadeAlerta severidade, List<RegraAcionada> regrasAcionadas,
			StatusRevisaoAlerta statusRevisao, String justificativaRevisao, Instant criadoEm, Instant revisadoEm) {
		super();
		this.id = id;
		this.transacaoId = transacaoId;
		this.contaId = contaId;
		this.valor = valor;
		this.meioPagamento = meioPagamento;
		this.score = score;
		this.severidade = severidade;
		this.regrasAcionadas = regrasAcionadas;
		this.statusRevisao = statusRevisao;
		this.justificativaRevisao = justificativaRevisao;
		this.criadoEm = criadoEm;
		this.revisadoEm = revisadoEm;
	}
	

	public AlertaFraude(String transacaoId, String contaId, BigDecimal valor, MeioPagamento meioPagamento, int score,
			SeveridadeAlerta severidade, List<RegraAcionada> regrasAcionadas,
			Instant criadoEm) {
		super();
		this.transacaoId = transacaoId;
		this.contaId = contaId;
		this.valor = valor;
		this.meioPagamento = meioPagamento;
		this.score = score;
		this.severidade = severidade;
		this.regrasAcionadas = regrasAcionadas;
		this.criadoEm = criadoEm;
	}

	public String getId() {
		return id;
	}

	public String getTransacaoId() {
		return transacaoId;
	}

	public String getContaId() {
		return contaId;
	}

	public BigDecimal getValor() {
		return valor;
	}

	public MeioPagamento getMeioPagamento() {
		return meioPagamento;
	}

	public int getScore() {
		return score;
	}

	public SeveridadeAlerta getSeveridade() {
		return severidade;
	}

	public List<RegraAcionada> getRegrasAcionadas() {
		return regrasAcionadas;
	}

	public StatusRevisaoAlerta getStatusRevisao() {
		return statusRevisao;
	}

	public String getJustificativaRevisao() {
		return justificativaRevisao;
	}

	public Instant getCriadoEm() {
		return criadoEm;
	}

	public Instant getRevisadoEm() {
		return revisadoEm;
	}
	
	public void registrarRevisao(StatusRevisaoAlerta novoStatus, String justificativa, Instant revisadoEm) {
		this.statusRevisao = novoStatus;
		this.justificativaRevisao = justificativa;
		this.revisadoEm = revisadoEm;
	}

}

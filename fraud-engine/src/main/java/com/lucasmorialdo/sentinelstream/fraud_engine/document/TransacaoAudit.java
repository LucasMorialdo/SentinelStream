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

import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.DecisaoAntifraude;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.enums.MeioPagamento;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.Localizacao;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.model.RegraAcionada;
import com.lucasmorialdo.sentinelstream.fraud_engine.domain.payload.DetalhesPagamento;

@Document(collection = "transacoes_audit")
@CompoundIndex(name = "idx_conta_ocorrida_em", def = "{'contaId': 1, 'ocorridaEm': -1}")
public class TransacaoAudit {

	@Id
	private String id;
	@Indexed(unique = true)
	private String transacaoId;
	private String contaId;
	@Field(targetType = FieldType.DECIMAL128)
	private BigDecimal valor;
	private String moeda;
	private MeioPagamento meioPagamento;
	private Localizacao localizacao;
	private DetalhesPagamento detalhesPagamento;
	private Instant ocorridaEm;
	private Instant processadaEm;
	private int score;
	private DecisaoAntifraude decisao;
	private List<RegraAcionada> regrasAcionadas;

	protected TransacaoAudit() {
	}
	
	@PersistenceCreator
	public TransacaoAudit(String id, String transacaoId, String contaId, BigDecimal valor, String moeda,
			MeioPagamento meioPagamento, Localizacao localizacao, DetalhesPagamento detalhesPagamento,
			Instant ocorridaEm, Instant processadaEm, int score, DecisaoAntifraude decisao,
			List<RegraAcionada> regrasAcionadas) {
		super();
		this.id = id;
		this.transacaoId = transacaoId;
		this.contaId = contaId;
		this.valor = valor;
		this.moeda = moeda;
		this.meioPagamento = meioPagamento;
		this.localizacao = localizacao;
		this.detalhesPagamento = detalhesPagamento;
		this.ocorridaEm = ocorridaEm;
		this.processadaEm = processadaEm;
		this.score = score;
		this.decisao = decisao;
		this.regrasAcionadas = regrasAcionadas;
	}
	

	public TransacaoAudit(String transacaoId, String contaId, BigDecimal valor, String moeda,
			MeioPagamento meioPagamento, Localizacao localizacao, DetalhesPagamento detalhesPagamento,
			Instant ocorridaEm, Instant processadaEm, int score, DecisaoAntifraude decisao,
			List<RegraAcionada> regrasAcionadas) {
		super();
		this.transacaoId = transacaoId;
		this.contaId = contaId;
		this.valor = valor;
		this.moeda = moeda;
		this.meioPagamento = meioPagamento;
		this.localizacao = localizacao;
		this.detalhesPagamento = detalhesPagamento;
		this.ocorridaEm = ocorridaEm;
		this.processadaEm = processadaEm;
		this.score = score;
		this.decisao = decisao;
		this.regrasAcionadas = regrasAcionadas;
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

	public String getMoeda() {
		return moeda;
	}

	public MeioPagamento getMeioPagamento() {
		return meioPagamento;
	}

	public Localizacao getLocalizacao() {
		return localizacao;
	}

	public DetalhesPagamento getDetalhesPagamento() {
		return detalhesPagamento;
	}

	public Instant getOcorridaEm() {
		return ocorridaEm;
	}

	public Instant getProcessadaEm() {
		return processadaEm;
	}

	public int getScore() {
		return score;
	}

	public DecisaoAntifraude getDecisao() {
		return decisao;
	}

	public List<RegraAcionada> getRegrasAcionadas() {
		return regrasAcionadas;
	}

}

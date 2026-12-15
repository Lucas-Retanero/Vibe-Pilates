package com.vibepilates.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;

/** Uma mensalidade. Datas ficam como texto ISO (2026-12-20). */
@Document(collection = "pagamentos")
public class Pagamento {
    @Id
    private String id;
    private String idMatricula;
    private String idUsuario;
    private String idPolo;
    private BigDecimal valor;
    private String vencimento;
    private String pagoEm;
    private String meio;
    private SituacaoPagamento situacao;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getIdMatricula() { return idMatricula; }
    public void setIdMatricula(String idMatricula) { this.idMatricula = idMatricula; }
    public String getIdUsuario() { return idUsuario; }
    public void setIdUsuario(String idUsuario) { this.idUsuario = idUsuario; }
    public String getIdPolo() { return idPolo; }
    public void setIdPolo(String idPolo) { this.idPolo = idPolo; }
    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
    public String getVencimento() { return vencimento; }
    public void setVencimento(String vencimento) { this.vencimento = vencimento; }
    public String getPagoEm() { return pagoEm; }
    public void setPagoEm(String pagoEm) { this.pagoEm = pagoEm; }
    public String getMeio() { return meio; }
    public void setMeio(String meio) { this.meio = meio; }
    public SituacaoPagamento getSituacao() { return situacao; }
    public void setSituacao(SituacaoPagamento situacao) { this.situacao = situacao; }
}

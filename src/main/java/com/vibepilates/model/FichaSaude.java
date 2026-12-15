package com.vibepilates.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Uma ficha por aluno; o id é o do próprio aluno. */
@Document(collection = "fichas_saude")
public class FichaSaude {
    @Id
    private String idUsuario;
    private String restricoes = "";
    private String observacoes = "";
    private boolean consentimento;
    private String consentimentoEm;

    public String getIdUsuario() { return idUsuario; }
    public void setIdUsuario(String idUsuario) { this.idUsuario = idUsuario; }
    public String getRestricoes() { return restricoes; }
    public void setRestricoes(String restricoes) { this.restricoes = restricoes; }
    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }
    public boolean isConsentimento() { return consentimento; }
    public void setConsentimento(boolean consentimento) { this.consentimento = consentimento; }
    public String getConsentimentoEm() { return consentimentoEm; }
    public void setConsentimentoEm(String consentimentoEm) { this.consentimentoEm = consentimentoEm; }
}

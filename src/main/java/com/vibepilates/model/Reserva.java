package com.vibepilates.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * O id é "idAula|idUsuario": o próprio banco garante uma reserva por aluno e aula.
 * Cancelar não apaga, muda a situação, e reservar de novo reativa a mesma reserva.
 */
@Document(collection = "reservas")
public class Reserva {
    @Id
    private String id;
    private String idAula;
    private String idPolo;
    private String idUsuario;
    private String data;
    private String horaInicio;
    private String horaFim;
    private String modalidade;
    private String professor;
    private SituacaoReserva situacao;
    private Instant criadaEm;
    private Instant canceladaEm;
    private Instant lembreteEm;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getIdAula() { return idAula; }
    public void setIdAula(String idAula) { this.idAula = idAula; }
    public String getIdPolo() { return idPolo; }
    public void setIdPolo(String idPolo) { this.idPolo = idPolo; }
    public String getIdUsuario() { return idUsuario; }
    public void setIdUsuario(String idUsuario) { this.idUsuario = idUsuario; }
    public String getData() { return data; }
    public void setData(String data) { this.data = data; }
    public String getHoraInicio() { return horaInicio; }
    public void setHoraInicio(String horaInicio) { this.horaInicio = horaInicio; }
    public String getHoraFim() { return horaFim; }
    public void setHoraFim(String horaFim) { this.horaFim = horaFim; }
    public String getModalidade() { return modalidade; }
    public void setModalidade(String modalidade) { this.modalidade = modalidade; }
    public String getProfessor() { return professor; }
    public void setProfessor(String professor) { this.professor = professor; }
    public SituacaoReserva getSituacao() { return situacao; }
    public void setSituacao(SituacaoReserva situacao) { this.situacao = situacao; }
    public Instant getCriadaEm() { return criadaEm; }
    public void setCriadaEm(Instant criadaEm) { this.criadaEm = criadaEm; }
    public Instant getCanceladaEm() { return canceladaEm; }
    public void setCanceladaEm(Instant canceladaEm) { this.canceladaEm = canceladaEm; }
    public Instant getLembreteEm() { return lembreteEm; }
    public void setLembreteEm(Instant lembreteEm) { this.lembreteEm = lembreteEm; }
}

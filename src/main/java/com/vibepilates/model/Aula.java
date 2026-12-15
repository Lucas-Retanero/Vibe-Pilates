package com.vibepilates.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Uma aula de verdade, numa data. É gerada a partir dos horários da unidade; o id é
 * determinístico, então gerar duas vezes não duplica. Datas e horas ficam como texto ISO.
 */
@Document(collection = "aulas")
public class Aula {
    @Id
    private String id;
    private String idPolo;
    private String modalidade;
    private String diaSemana;
    private String data;       // 2026-12-21
    private String horaInicio; // 08:00
    private String horaFim;
    private String professor;
    private int capacidade;
    private int vagasOcupadas;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getIdPolo() { return idPolo; }
    public void setIdPolo(String idPolo) { this.idPolo = idPolo; }
    public String getModalidade() { return modalidade; }
    public void setModalidade(String modalidade) { this.modalidade = modalidade; }
    public String getDiaSemana() { return diaSemana; }
    public void setDiaSemana(String diaSemana) { this.diaSemana = diaSemana; }
    public String getData() { return data; }
    public void setData(String data) { this.data = data; }
    public String getHoraInicio() { return horaInicio; }
    public void setHoraInicio(String horaInicio) { this.horaInicio = horaInicio; }
    public String getHoraFim() { return horaFim; }
    public void setHoraFim(String horaFim) { this.horaFim = horaFim; }
    public String getProfessor() { return professor; }
    public void setProfessor(String professor) { this.professor = professor; }
    public int getCapacidade() { return capacidade; }
    public void setCapacidade(int capacidade) { this.capacidade = capacidade; }
    public int getVagasOcupadas() { return vagasOcupadas; }
    public void setVagasOcupadas(int vagasOcupadas) { this.vagasOcupadas = vagasOcupadas; }
}

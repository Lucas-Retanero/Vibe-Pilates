package com.vibepilates.model.dto;

import com.vibepilates.model.Aula;

public record AulaResposta(String id, String idPolo, String modalidade, String data, String diaSemana,
                           String horaInicio, String horaFim, String professor, int capacidade,
                           int vagasOcupadas, int vagas, String minhaReserva) {

    public static AulaResposta de(Aula a, String minhaReserva) {
        return new AulaResposta(a.getId(), a.getIdPolo(), a.getModalidade(), a.getData(), a.getDiaSemana(),
                a.getHoraInicio(), a.getHoraFim(), a.getProfessor(), a.getCapacidade(), a.getVagasOcupadas(),
                Math.max(0, a.getCapacidade() - a.getVagasOcupadas()), minhaReserva);
    }
}

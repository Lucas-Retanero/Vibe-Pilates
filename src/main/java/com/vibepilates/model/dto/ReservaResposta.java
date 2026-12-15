package com.vibepilates.model.dto;

import com.vibepilates.model.Reserva;

public record ReservaResposta(String id, String idAula, String idPolo, String idUsuario, String nomeAluno,
                              String data, String horaInicio, String horaFim, String modalidade,
                              String professor, String situacao) {

    public static ReservaResposta de(Reserva r, String nomeAluno) {
        return new ReservaResposta(r.getId(), r.getIdAula(), r.getIdPolo(), r.getIdUsuario(), nomeAluno,
                r.getData(), r.getHoraInicio(), r.getHoraFim(), r.getModalidade(), r.getProfessor(),
                r.getSituacao().name());
    }
}

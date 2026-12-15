package com.vibepilates.model.dto;

import com.vibepilates.model.Pagamento;

public record PagamentoResposta(String id, String idUsuario, String nomeAluno, String idPolo, String valor,
                                String vencimento, String pagoEm, String meio, String situacao) {

    public static PagamentoResposta de(Pagamento p, String nomeAluno) {
        return new PagamentoResposta(p.getId(), p.getIdUsuario(), nomeAluno, p.getIdPolo(),
                p.getValor().setScale(2).toPlainString(), p.getVencimento(), p.getPagoEm(), p.getMeio(), p.getSituacao().name());
    }
}

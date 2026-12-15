package com.vibepilates.model.dto;

public record PainelResumo(long alunosAtivos, long aulasHoje, long reservasHoje, long reservasProximos7Dias,
                           int ocupacaoProximos7Dias, String receitaMes, long pagamentosAtrasados, String valorEmAtraso) {
}

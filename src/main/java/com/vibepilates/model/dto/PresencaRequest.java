package com.vibepilates.model.dto;

import com.vibepilates.model.SituacaoReserva;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PresencaRequest(@NotBlank String idUsuario, @NotNull SituacaoReserva situacao) {
}

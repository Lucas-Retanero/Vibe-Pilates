package com.vibepilates.model.dto;

import java.util.Date;

public record ConversaResposta(String idUsuario, String nome, String ultimaMensagem, Date dataHora, long naoLidas) {
}

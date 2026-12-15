package com.vibepilates.model.dto;

import java.util.Date;

public record MensagemResposta(String id, String idRemetente, String idDestinatario, String mensagem, Date dataHora, boolean lida) {
}

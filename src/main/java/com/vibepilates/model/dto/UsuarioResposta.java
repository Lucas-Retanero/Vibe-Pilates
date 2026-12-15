package com.vibepilates.model.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.vibepilates.model.Usuario;
import com.vibepilates.model.embedded.Endereco;

import java.util.Date;

/** O que sai da API sobre um usuário. A senha nunca faz parte. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record UsuarioResposta(String idUsuario, String nome, String email, String telefone, String cpf,
                              Date dataNasc, Date dataCad, Endereco endereco, String tipo, String permissao,
                              Boolean estado) {

    public static UsuarioResposta completa(Usuario u) {
        return new UsuarioResposta(u.getIdUsuario(), u.getNome(), u.getEmail(), u.getTelefone(), u.getCpf(),
                u.getDataNasc(), u.getDataCad(), u.getEndereco(), u.getTipo(), u.getPermissao(), u.isEstado());
    }

    /** Perfil público da equipe: o aluno precisa do nome do professor. */
    public static UsuarioResposta publica(Usuario u) {
        return new UsuarioResposta(u.getIdUsuario(), u.getNome(), null, null, null, null, null, null, null,
                null, null);
    }
}

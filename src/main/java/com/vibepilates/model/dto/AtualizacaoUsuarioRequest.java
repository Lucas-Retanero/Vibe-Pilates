package com.vibepilates.model.dto;

import com.vibepilates.model.embedded.Endereco;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

import java.util.Date;

/** Campos nulos não são alterados. E-mail, senha, perfil e situação: só o administrador. */
public record AtualizacaoUsuarioRequest(
        @Size(min = 1, max = 120, message = "Nome inválido.") String nome,
        @Size(max = 20, message = "Telefone muito longo.") String telefone,
        @Size(max = 14, message = "CPF inválido.") String cpf,
        Date dataNasc,
        Endereco endereco,
        @Email(message = "E-mail inválido.") String email,
        @Size(min = 8, max = 72, message = "A senha precisa ter de 8 a 72 caracteres.") String senha,
        String permissao,
        Boolean estado) {
}

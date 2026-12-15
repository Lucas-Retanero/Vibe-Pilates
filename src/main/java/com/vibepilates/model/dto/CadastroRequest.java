package com.vibepilates.model.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Só o que um visitante pode informar: perfil e situação são decididos pelo servidor. */
public record CadastroRequest(
        @NotBlank(message = "Informe seu nome.") @Size(max = 120, message = "Nome muito longo.") String nome,
        @NotBlank(message = "Informe o e-mail.") @Email(message = "E-mail inválido.") String email,
        @NotBlank(message = "Informe a senha.")
        @Size(min = 8, max = 72, message = "A senha precisa ter de 8 a 72 caracteres.") String senha,
        @Size(max = 20, message = "Telefone muito longo.") String telefone) {
}

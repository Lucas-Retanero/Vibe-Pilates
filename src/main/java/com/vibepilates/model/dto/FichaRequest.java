package com.vibepilates.model.dto;

import jakarta.validation.constraints.Size;

public record FichaRequest(@Size(max = 1000) String restricoes, @Size(max = 1000) String observacoes, boolean consentimento) {
}

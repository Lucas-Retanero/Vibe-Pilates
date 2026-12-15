package com.vibepilates.model.dto;

import jakarta.validation.constraints.NotBlank;

public record PagarRequest(@NotBlank String meio) {
}

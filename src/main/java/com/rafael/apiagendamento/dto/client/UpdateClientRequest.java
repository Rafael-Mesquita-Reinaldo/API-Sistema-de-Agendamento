package com.rafael.apiagendamento.dto.client;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateClientRequest(
        @Pattern(regexp = ".*\\S.*")
        @Size(max = 255)
        String nome,
        @Pattern(regexp = "\\d{10,11}",message = "Número inválido.")
        String telefone
) {
}

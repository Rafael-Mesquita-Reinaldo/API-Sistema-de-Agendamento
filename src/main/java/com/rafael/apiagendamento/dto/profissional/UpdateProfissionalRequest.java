package com.rafael.apiagendamento.dto.profissional;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfissionalRequest(
        @Size(max = 255)
        @Pattern(regexp = ".*\\S.*")
        String nome,
        @Size(max = 255)
        @Pattern(regexp = ".*\\S.*")
        String especialidade
) {
}

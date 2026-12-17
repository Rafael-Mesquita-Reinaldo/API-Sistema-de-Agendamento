package com.rafael.apiagendamento.dto.users;

import com.rafael.apiagendamento.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Locale;
import java.util.UUID;

public record UpdateUserRequest(
        @NotNull(message = "Campo id para atualizar é obrigatório!")
        UUID id,
        @NotBlank(message = "Campo email é obrigatório!")
        @Email(message = "Email inválido")
        String email,
        @NotBlank(message = "Campo email é obrigatório!")
        String senha
) {
    public UpdateUserRequest{
        if(email != null){
            email = email.trim().toLowerCase(Locale.ROOT);
        }
    }
}

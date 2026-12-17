package com.rafael.apiagendamento.dto.users;

import com.rafael.apiagendamento.model.Role;
import jakarta.validation.constraints.*;

import java.util.Locale;
import java.util.UUID;

public record AdminUpdateUserRequest(
        @NotNull(message = "Campo id para atualizar é obrigatório!")
        UUID id,
        @Email(message = "Email inválido")
        String email,
        @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.")
        @Pattern(regexp = ".*\\S.*")
        String senha,
        Role role
) {
        public AdminUpdateUserRequest {
                if(email != null){
                        email = email.trim().toLowerCase(Locale.ROOT);
                }
        }
}

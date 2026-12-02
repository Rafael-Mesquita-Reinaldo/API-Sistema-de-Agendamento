package com.rafael.apiagendamento.dto.users;

import com.rafael.apiagendamento.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Locale;

public record CreateUserRequest(
        @NotBlank(message = "Campo email é obrigatório!")
        @Email(message = "Email inválido")
        String email,
        @NotBlank(message = "Campo email é obrigatório!")
        String senha

) {
        public CreateUserRequest{
                if(email != null){
                        email = email.trim().toLowerCase(Locale.ROOT);
                }
        }
}

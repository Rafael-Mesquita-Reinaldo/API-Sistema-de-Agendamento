package com.rafael.apiagendamento.dto.client;

import com.rafael.apiagendamento.dto.users.UserResponse;

import java.util.UUID;

public record ClientResponse(
        UUID id,
        String nome,
        String telefone,
        UserResponse userResponse
) {

}

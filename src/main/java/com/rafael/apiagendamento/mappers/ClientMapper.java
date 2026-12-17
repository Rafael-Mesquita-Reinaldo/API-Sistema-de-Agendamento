package com.rafael.apiagendamento.mappers;

import com.rafael.apiagendamento.dto.client.ClientResponse;
import com.rafael.apiagendamento.dto.client.CreateClientRequest;
import com.rafael.apiagendamento.dto.client.UpdateClientRequest;
import com.rafael.apiagendamento.model.Client;
import org.mapstruct.*;

@Mapper(componentModel = "spring",uses = UserMapper.class)
public interface ClientMapper {

    @Mapping(source = "createUserRequest",target = "usuario")
    @Mapping(target = "id",ignore = true)
    Client toEntityCreate(CreateClientRequest createClientRequest);

    @Mapping(target = "id",ignore = true)
    @Mapping(target = "updateUserRequest",ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void entityUpdate(UpdateClientRequest updateClientRequest, @MappingTarget Client client);

    @Mapping(source = "usuario",target = "userResponse")
    ClientResponse toResponse(Client client);

}

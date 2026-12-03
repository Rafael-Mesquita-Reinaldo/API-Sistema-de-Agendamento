package com.rafael.apiagendamento.mappers;

import com.rafael.apiagendamento.dto.users.AdminCreateUserRequest;
import com.rafael.apiagendamento.dto.users.CreateUserRequest;
import com.rafael.apiagendamento.dto.users.UpdateUserRequest;
import com.rafael.apiagendamento.dto.users.UserResponse;
import com.rafael.apiagendamento.model.UserModel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "id",ignore = true)
    @Mapping(target = "role",ignore = true)
    UserModel toEntityCreate(CreateUserRequest createUserRequest);

    @Mapping(target = "id",ignore = true)
    UserModel toEntityAdminCreate(AdminCreateUserRequest adminCreateUserRequest);

    @Mapping(target = "id", ignore = true)
    void EntityUpdate(UpdateUserRequest updateUserRequest, @MappingTarget UserModel userModel);
    UserResponse toResponse(UserModel usuario);
}

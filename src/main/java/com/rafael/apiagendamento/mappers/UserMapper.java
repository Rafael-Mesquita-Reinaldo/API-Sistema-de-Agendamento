package com.rafael.apiagendamento.mappers;

import com.rafael.apiagendamento.dto.users.*;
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
    void EntityUpdateAdmin(AdminUpdateUserRequest AdminupdateUserRequest, @MappingTarget UserModel userModel);
    void EntityUpdateAdmin(UpdateUserRequest updateUserRequest,@MappingTarget UserModel userModel);
    UserResponse toResponse(UserModel usuario);
}

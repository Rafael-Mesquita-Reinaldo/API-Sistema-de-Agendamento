package com.rafael.apiagendamento.mappers;

import com.rafael.apiagendamento.dto.users.*;
import com.rafael.apiagendamento.model.UserModel;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "id",ignore = true)
    @Mapping(target = "role",ignore = true)
    UserModel toEntityCreate(CreateUserRequest createUserRequest);

    @Mapping(target = "id",ignore = true)
    UserModel toEntityAdminCreate(AdminCreateUserRequest adminCreateUserRequest);

    @Mapping(target = "id", ignore = true)
    void EntityUpdateAdmin(AdminUpdateUserRequest AdminupdateUserRequest, @MappingTarget UserModel userModel);
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "senha", ignore = true)
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void EntityUpdate(UpdateUserRequest updateUserRequest,@MappingTarget UserModel userModel);
    UserResponse toResponse(UserModel usuario);
}
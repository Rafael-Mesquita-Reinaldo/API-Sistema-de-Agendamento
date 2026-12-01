package com.rafael.apiagendamento.service;

import com.rafael.apiagendamento.dto.users.AdminCreateUserRequest;
import com.rafael.apiagendamento.dto.users.CreateUserRequest;
import com.rafael.apiagendamento.dto.users.UpdateUserRequest;
import com.rafael.apiagendamento.dto.users.UserResponse;
import com.rafael.apiagendamento.exceptions.ConflitoException;
import com.rafael.apiagendamento.exceptions.DadosNaoEncontradoException;
import com.rafael.apiagendamento.mappers.UserMapper;
import com.rafael.apiagendamento.model.UserModel;
import com.rafael.apiagendamento.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse create(AdminCreateUserRequest adminCreateUserRequest){
        if (userRepository.existsByEmail(adminCreateUserRequest.email())){
            throw new ConflitoException("Email existente.");
        }
        UserModel userModel = userMapper.toEntityAdminCreate(adminCreateUserRequest);
        userModel.setSenha(passwordEncoder.encode(userModel.getSenha()));

        return userMapper.toResponse(userRepository.save(userModel));
    }

    public UserResponse searchById(UUID id){
         UserModel userModel = userRepository.findById(id).orElseThrow(()-> new DadosNaoEncontradoException(id));
        return userMapper.toResponse(userModel);
    }

    @Transactional
    public UserResponse update(UpdateUserRequest updateUserRequest){
        if (updateUserRequest.id()== null){
            throw new IllegalArgumentException("Para atualizar, é necessário do ID!");
        }
        UserModel userModel =  userRepository.findById(updateUserRequest.id()).orElseThrow(()-> new DadosNaoEncontradoException(updateUserRequest.id()));
        if (userRepository.existsByEmailAndIdNot(updateUserRequest.email(),updateUserRequest.id())){
            throw new ConflitoException("Email Existente.");
        }
        userMapper.EntityUpdate(updateUserRequest, userModel);
        userModel.setSenha(passwordEncoder.encode(updateUserRequest.senha()));
        return userMapper.toResponse(userModel);
    }

    @Transactional
    public void delete(UUID id){
        if (!userRepository.existsById(id)){
            throw new IllegalArgumentException("Usuário não encontrado");
        }
        userRepository.deleteById(id);
    }

}

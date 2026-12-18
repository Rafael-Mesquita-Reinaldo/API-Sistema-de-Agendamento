package com.rafael.apiagendamento.service;

import com.rafael.apiagendamento.dto.profissional.CreateProfissionalRequest;
import com.rafael.apiagendamento.dto.profissional.ProfissionalResponse;
import com.rafael.apiagendamento.dto.profissional.UpdateProfissionalRequest;
import com.rafael.apiagendamento.dto.users.UpdateUserRequest;
import com.rafael.apiagendamento.exceptions.ConflitoException;
import com.rafael.apiagendamento.exceptions.DadosNaoEncontradoException;
import com.rafael.apiagendamento.mappers.ProfissionalMapper;
import com.rafael.apiagendamento.mappers.UserMapper;
import com.rafael.apiagendamento.model.Client;
import com.rafael.apiagendamento.model.Profissional;
import com.rafael.apiagendamento.model.Role;
import com.rafael.apiagendamento.model.UserModel;
import com.rafael.apiagendamento.repository.ProfissionalRepository;
import com.rafael.apiagendamento.repository.UserRepository;
import com.rafael.apiagendamento.specification.ProfissionalSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProfissionalService {

    private final ProfissionalRepository profissionalRepository;
    private final ProfissionalMapper profissionalMapper;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    @Transactional
    public ProfissionalResponse create(CreateProfissionalRequest createProfissionalRequest){
        Profissional profissional = profissionalMapper.toEntityCreate(createProfissionalRequest);
        if (userRepository.existsByEmail(profissional.getUsuario().getEmail())){
            throw new ConflitoException("Email existente");
        }
        profissional.getUsuario().setRole(Role.PROFISSIONAL);
        profissional.getUsuario().setSenha(passwordEncoder.encode(profissional.getUsuario().getSenha()));
        profissional.setUsuario(userRepository.save(profissional.getUsuario()));
        return profissionalMapper.toResponse(profissionalRepository.save(profissional));
    }


    public ProfissionalResponse searchById(UUID id,UserDetails usuarioLogado){
        Profissional profissional = profissionalRepository.findById(id).orElseThrow(() -> new DadosNaoEncontradoException(id));
        verificarDono(profissional,usuarioLogado);
        return profissionalMapper.toResponse(profissional);
    }

    @Transactional
    public ProfissionalResponse update(UpdateProfissionalRequest updateProfissionalRequest,UUID id,UserDetails usuarioLogado){
        Profissional profissional = profissionalRepository.findById(id).orElseThrow(()-> new DadosNaoEncontradoException(id));
        verificarDono(profissional,usuarioLogado);
        UpdateUserRequest userRequest = updateProfissionalRequest.updateUserRequest();
        if (userRequest!=null){
            UserModel userModel = profissional.getUsuario();

            if (userRequest.email()!=null && userRepository.existsByEmailAndIdNot(userRequest.email(),userModel.getId())){
                throw new ConflitoException("Email existente.");
            }
            userMapper.EntityUpdate(userRequest,userModel);
            if(userRequest.senha()!=null){
                userModel.setSenha(passwordEncoder.encode(userRequest.senha()));
            }
        }

        profissionalMapper.updateEntity(updateProfissionalRequest,profissional);
        return profissionalMapper.toResponse(profissional);
    }
    @Transactional
    public void delete(UUID id){
        Profissional profissional = profissionalRepository.findById(id).orElseThrow(() -> new DadosNaoEncontradoException(id));
        profissionalRepository.delete(profissional);
    }

    public Page<ProfissionalResponse> searchSpecs(String nome, String especialidade, String email, Integer numeroPagina, Integer tamanhoPagina){
        Specification<Profissional> specs = Specification.unrestricted();

        if (nome != null&&!nome.isBlank()){
            specs = specs.and(ProfissionalSpecification.nomeProfissionalLike(nome));
        }
        if(especialidade != null&&!especialidade.isBlank()){
            specs = specs.and(ProfissionalSpecification.especialidadeProfissionalLike(especialidade));
        }
        if (email!=null&&!email.isBlank()){
            specs = specs.and(ProfissionalSpecification.emailUserLike(email));
        }

        Pageable page = PageRequest.of(numeroPagina,tamanhoPagina, Sort.by("nome").ascending());
        Page<Profissional> resultadoPesquisa= profissionalRepository.findAll(specs,page);
        return resultadoPesquisa.map(profissionalMapper::toResponse);
    }
    private void verificarDono(Profissional profissional, UserDetails usuarioLogado) {
        boolean isProfissional = usuarioLogado.getAuthorities().stream().anyMatch(authority-> authority.getAuthority().equals("ROLE_PROFISSIONAL"));
        if (isProfissional &&  !profissional.getUsuario().getEmail().equals(usuarioLogado.getUsername())){
            throw new AccessDeniedException("Esses dados não pertence ao seu usuário.");
        }

    }
}

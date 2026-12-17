package com.rafael.apiagendamento.service;

import com.rafael.apiagendamento.dto.client.ClientResponse;
import com.rafael.apiagendamento.dto.client.CreateClientRequest;
import com.rafael.apiagendamento.dto.client.UpdateClientRequest;
import com.rafael.apiagendamento.dto.users.UpdateUserRequest;
import com.rafael.apiagendamento.exceptions.ConflitoException;
import com.rafael.apiagendamento.exceptions.DadosNaoEncontradoException;
import com.rafael.apiagendamento.mappers.ClientMapper;
import com.rafael.apiagendamento.mappers.UserMapper;
import com.rafael.apiagendamento.model.Client;
import com.rafael.apiagendamento.model.Role;
import com.rafael.apiagendamento.model.UserModel;
import com.rafael.apiagendamento.repository.ClientRepository;
import com.rafael.apiagendamento.repository.UserRepository;
import com.rafael.apiagendamento.specification.ClientSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClientService {

    private final ClientRepository clientRepository;
    private final ClientMapper clientMapper;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    @Transactional
    public ClientResponse create(CreateClientRequest createClientRequest){
        Client client = clientMapper.toEntityCreate(createClientRequest);
        if (userRepository.existsByEmail(client.getUsuario().getEmail())){
            throw new ConflitoException("Email existente");
        }
        client.getUsuario().setRole(Role.CLIENTE);
        client.getUsuario().setSenha(passwordEncoder.encode(client.getUsuario().getSenha()));
        client.setUsuario(userRepository.save(client.getUsuario()));
        return clientMapper.toResponse(clientRepository.save(client));
    }

    public ClientResponse searchById(UUID id, UserDetails usuarioLogado){
        Client client = clientRepository.findById(id).orElseThrow(()-> new DadosNaoEncontradoException(id));
        verificarDono(client,usuarioLogado);
        return clientMapper.toResponse(client);
    }

    @Transactional
    public ClientResponse update(UpdateClientRequest updateClientRequest,UUID id,UserDetails usuarioLogado){
        Client client = clientRepository.findById(id).orElseThrow(()-> new DadosNaoEncontradoException(id));
        verificarDono(client,usuarioLogado);
        UpdateUserRequest userRequest = updateClientRequest.updateUserRequest();
        if (userRequest != null){
            UserModel userModel = client.getUsuario();

            if (userRequest.email() != null && userRepository.existsByEmailAndIdNot(userRequest.email(),userModel.getId())){
                throw new ConflitoException("Email existente.");
            }
            userMapper.EntityUpdate(userRequest,userModel);
            if (userRequest.senha() != null){
                userModel.setSenha(passwordEncoder.encode(userModel.getSenha()));
            }
        }
        clientMapper.entityUpdate(updateClientRequest,client);
        return clientMapper.toResponse(client);

    }
    @Transactional
    public void delete(UUID id){
        if (!clientRepository.existsById(id)){
            throw new DadosNaoEncontradoException(id);
        }
        clientRepository.deleteById(id);
    }

    public Page<ClientResponse> searchSpecs(String nome, String telefone,String email, Integer numeroPagina,Integer tamanhoPagina){
        Specification<Client> specs = Specification.unrestricted();

        if (nome != null&& !nome.isBlank()){
            specs = specs.and(ClientSpecification.nomeClientLike(nome));
        }
        if (telefone != null&&!telefone.isBlank()){
            specs = specs.and(ClientSpecification.telefoneClientEqual(telefone));
        }
        if (email != null&&!email.isBlank()){
            specs = specs.and(ClientSpecification.emailUserLike(email));
        }
        Pageable page = PageRequest.of(numeroPagina,tamanhoPagina, Sort.by("nome").ascending());

        Page<Client> resultado = clientRepository.findAll(specs,page);

        return resultado.map(clientMapper::toResponse);

    }
    private void verificarDono(Client client, UserDetails usuarioLogado){
        boolean isCliente = usuarioLogado.getAuthorities().stream().anyMatch(authority-> authority.getAuthority().equals("ROLE_CLIENTE"));
        if (isCliente &&  !client.getUsuario().getEmail().equals(usuarioLogado.getUsername())){
            throw new AccessDeniedException("Esses dados não pertence ao seu usuário.");
        }

    }
    
}

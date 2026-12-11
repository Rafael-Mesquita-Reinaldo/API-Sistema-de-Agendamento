package com.rafael.apiagendamento.service;

import com.rafael.apiagendamento.dto.client.ClientResponse;
import com.rafael.apiagendamento.dto.client.CreateClientRequest;
import com.rafael.apiagendamento.dto.client.UpdateClientRequest;
import com.rafael.apiagendamento.dto.users.CreateUserRequest;
import com.rafael.apiagendamento.dto.users.UserResponse;
import com.rafael.apiagendamento.exceptions.ConflitoException;
import com.rafael.apiagendamento.exceptions.DadosNaoEncontradoException;
import com.rafael.apiagendamento.mappers.ClientMapper;
import com.rafael.apiagendamento.model.Client;
import com.rafael.apiagendamento.model.Role;
import com.rafael.apiagendamento.model.UserModel;
import com.rafael.apiagendamento.repository.ClientRepository;
import com.rafael.apiagendamento.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ClientServiceTest {

    @Mock
    private ClientRepository clientRepository;
    @Mock
    private ClientMapper clientMapper;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private ClientService clientService;

    private static final String EMAIL = "rafael@email.com";

    private UserDetails usuarioLogado(String email, String role){
        return User.withUsername(email).password("senha").roles(role).build();
    }

    private Client clientSalvo(UUID id){
        UserModel usuario = new UserModel(EMAIL,"senhaCriptografada", Role.CLIENTE);
        usuario.setId(UUID.randomUUID());
        Client client = new Client("Rafael","11999999999",usuario);
        client.setId(id);
        return client;
    }

    private ClientResponse responseDe(Client client){
        UserModel usuario = client.getUsuario();
        return new ClientResponse(client.getId(), client.getNome(), client.getTelefone(),
                new UserResponse(usuario.getId(), usuario.getEmail(), usuario.getRole()));
    }

    @Test
    void cadastrarCliente(){
        CreateClientRequest request = new CreateClientRequest("Rafael","11999999999",new CreateUserRequest(EMAIL,"123456"));

        UserModel usuario = new UserModel(EMAIL,"123456",null);
        Client client = new Client("Rafael","11999999999",usuario);

        UserModel usuarioSalvo = new UserModel(EMAIL,"senhaCriptografada",Role.CLIENTE);
        usuarioSalvo.setId(UUID.randomUUID());

        Client clientSalvo = clientSalvo(UUID.randomUUID());
        clientSalvo.setUsuario(usuarioSalvo);
        ClientResponse responseEsperado = responseDe(clientSalvo);

        when(clientMapper.toEntityCreate(request)).thenReturn(client);
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("senhaCriptografada");
        when(userRepository.save(usuario)).thenReturn(usuarioSalvo);
        when(clientRepository.save(client)).thenReturn(clientSalvo);
        when(clientMapper.toResponse(clientSalvo)).thenReturn(responseEsperado);

        ClientResponse resultado = clientService.create(request);

        assertEquals(responseEsperado,resultado);
        assertEquals(Role.CLIENTE, usuario.getRole());
        assertEquals("senhaCriptografada", usuario.getSenha());
        assertSame(usuarioSalvo, client.getUsuario());

        verify(userRepository).existsByEmail(EMAIL);
        verify(passwordEncoder).encode("123456");
        verify(userRepository).save(usuario);
        verify(clientRepository).save(client);
        verify(clientMapper).toResponse(clientSalvo);
    }

    @Test
    void cadastrarClienteComEmailExistente(){
        CreateClientRequest request = new CreateClientRequest("Rafael","11999999999",new CreateUserRequest(EMAIL,"123456"));
        Client client = new Client("Rafael","11999999999",new UserModel(EMAIL,"123456",null));

        when(clientMapper.toEntityCreate(request)).thenReturn(client);
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        assertThrows(ConflitoException.class, ()-> clientService.create(request));

        verify(userRepository).existsByEmail(EMAIL);
        verify(userRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder, clientRepository);
        verify(clientMapper, never()).toResponse(any());
    }

    @Test
    void buscarClientePorIdSendoODono(){
        UUID id = UUID.randomUUID();
        Client client = clientSalvo(id);
        ClientResponse responseEsperado = responseDe(client);

        when(clientRepository.findById(id)).thenReturn(Optional.of(client));
        when(clientMapper.toResponse(client)).thenReturn(responseEsperado);

        ClientResponse resultado = clientService.searchById(id, usuarioLogado(EMAIL,"CLIENTE"));

        assertEquals(responseEsperado,resultado);
        verify(clientRepository).findById(id);
        verify(clientMapper).toResponse(client);
    }

    @Test
    void buscarClientePorIdComoAdmin(){
        UUID id = UUID.randomUUID();
        Client client = clientSalvo(id);
        ClientResponse responseEsperado = responseDe(client);

        when(clientRepository.findById(id)).thenReturn(Optional.of(client));
        when(clientMapper.toResponse(client)).thenReturn(responseEsperado);

        ClientResponse resultado = clientService.searchById(id, usuarioLogado("admin@email.com","ADMIN"));

        assertEquals(responseEsperado,resultado);
    }

    @Test
    void buscarClientePorIdDeOutroCliente(){
        UUID id = UUID.randomUUID();
        Client client = clientSalvo(id);

        when(clientRepository.findById(id)).thenReturn(Optional.of(client));

        assertThrows(AccessDeniedException.class,
                ()-> clientService.searchById(id, usuarioLogado("outro@email.com","CLIENTE")));

        verify(clientRepository).findById(id);
        verifyNoInteractions(clientMapper);
    }

    @Test
    void buscarClienteNaoEncontrado(){
        UUID id = UUID.randomUUID();

        when(clientRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(DadosNaoEncontradoException.class,
                ()-> clientService.searchById(id, usuarioLogado(EMAIL,"CLIENTE")));

        verify(clientRepository).findById(id);
        verifyNoInteractions(clientMapper);
    }

    @Test
    void atualizarClienteSendoODono(){
        UUID id = UUID.randomUUID();
        Client client = clientSalvo(id);
        UpdateClientRequest request = new UpdateClientRequest("Rafael Reinaldo","11988888888");
        doAnswer(invocation -> {
            client.setNome(request.nome());
            client.setTelefone(request.telefone());
            return null;
        }).when(clientMapper).entityUpdate(request,client);
        ClientResponse responseEsperado = responseDe(client);

        when(clientMapper.toResponse(client)).thenAnswer(invocation -> responseDe(client));
        when(clientRepository.findById(id)).thenReturn(Optional.of(client));
        when(clientMapper.toResponse(client)).thenReturn(responseEsperado);

        ClientResponse resultado = clientService.update(request,id,usuarioLogado(EMAIL,"CLIENTE"));

        assertEquals(responseEsperado,resultado);
        verify(clientRepository).findById(id);
        verify(clientMapper).entityUpdate(request,client);
        verify(clientMapper).toResponse(client);
        verify(clientRepository, never()).save(any());
    }

    @Test
    void atualizarClienteComoAdmin(){
        UUID id = UUID.randomUUID();
        Client client = clientSalvo(id);
        UpdateClientRequest request = new UpdateClientRequest("Rafael Reinaldo",null);
        ClientResponse responseEsperado = responseDe(client);

        when(clientRepository.findById(id)).thenReturn(Optional.of(client));
        when(clientMapper.toResponse(client)).thenReturn(responseEsperado);

        ClientResponse resultado = clientService.update(request,id,usuarioLogado("admin@email.com","ADMIN"));

        assertEquals(responseEsperado,resultado);
        verify(clientMapper).entityUpdate(request,client);
    }

    @Test
    void atualizarClienteDeOutroCliente(){
        UUID id = UUID.randomUUID();
        Client client = clientSalvo(id);
        UpdateClientRequest request = new UpdateClientRequest("Rafael Reinaldo","11988888888");

        when(clientRepository.findById(id)).thenReturn(Optional.of(client));

        assertThrows(AccessDeniedException.class,
                ()-> clientService.update(request,id,usuarioLogado("outro@email.com","CLIENTE")));

        verify(clientMapper, never()).entityUpdate(any(),any());
        verify(clientMapper, never()).toResponse(any());
    }

    @Test
    void atualizarClienteNaoEncontrado(){
        UUID id = UUID.randomUUID();
        UpdateClientRequest request = new UpdateClientRequest("Rafael Reinaldo","11988888888");

        when(clientRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(DadosNaoEncontradoException.class,
                ()-> clientService.update(request,id,usuarioLogado(EMAIL,"CLIENTE")));

        verify(clientRepository).findById(id);
        verifyNoInteractions(clientMapper);
    }


    @Test
    void deletarClienteEncontrado(){
        UUID id = UUID.randomUUID();

        when(clientRepository.existsById(id)).thenReturn(true);

        clientService.delete(id);

        verify(clientRepository).existsById(id);
        verify(clientRepository).deleteById(id);
    }

    @Test
    void deletarClienteNaoEncontrado(){
        UUID id = UUID.randomUUID();

        when(clientRepository.existsById(id)).thenReturn(false);

        assertThrows(DadosNaoEncontradoException.class, ()-> clientService.delete(id));

        verify(clientRepository).existsById(id);
        verify(clientRepository, never()).deleteById(any());
    }


    @Test
    void buscarClientesComFiltros(){
        Integer numeroPagina = 0;
        Integer tamanhoPagina = 5;
        Pageable pageable = PageRequest.of(numeroPagina,tamanhoPagina,Sort.by("nome").ascending());

        Client client1 = clientSalvo(UUID.randomUUID());
        Client client2 = clientSalvo(UUID.randomUUID());
        client2.setNome("Rafaela");

        ClientResponse response1 = responseDe(client1);
        ClientResponse response2 = responseDe(client2);

        Page<Client> pagina = new PageImpl<>(List.of(client1,client2),pageable,2);

        when(clientRepository.findAll(any(Specification.class),eq(pageable))).thenReturn(pagina);
        when(clientMapper.toResponse(client1)).thenReturn(response1);
        when(clientMapper.toResponse(client2)).thenReturn(response2);

        Page<ClientResponse> resultado = clientService.searchSpecs("rafa","11999999999",EMAIL,numeroPagina,tamanhoPagina);

        assertEquals(new PageImpl<>(List.of(response1,response2),pageable,2), resultado);
        verify(clientRepository).findAll(any(Specification.class),eq(pageable));
        verify(clientMapper).toResponse(client1);
        verify(clientMapper).toResponse(client2);
    }

    @Test
    void buscarClientesSemFiltrosESemResultado(){
        Integer numeroPagina = 0;
        Integer tamanhoPagina = 5;
        Pageable pageable = PageRequest.of(numeroPagina,tamanhoPagina,Sort.by("nome").ascending());

        when(clientRepository.findAll(any(Specification.class),eq(pageable))).thenReturn(Page.empty(pageable));

        Page<ClientResponse> resultado = clientService.searchSpecs(null," ","",numeroPagina,tamanhoPagina);

        assertTrue(resultado.isEmpty());
        verify(clientRepository).findAll(any(Specification.class),eq(pageable));
        verifyNoInteractions(clientMapper);
    }
}

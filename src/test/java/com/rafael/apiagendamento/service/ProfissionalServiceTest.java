package com.rafael.apiagendamento.service;

import com.rafael.apiagendamento.dto.profissional.CreateProfissionalRequest;
import com.rafael.apiagendamento.dto.profissional.ProfissionalResponse;
import com.rafael.apiagendamento.dto.profissional.UpdateProfissionalRequest;
import com.rafael.apiagendamento.dto.users.CreateUserRequest;
import com.rafael.apiagendamento.dto.users.UpdateUserRequest;
import com.rafael.apiagendamento.dto.users.UserResponse;
import com.rafael.apiagendamento.exceptions.ConflitoException;
import com.rafael.apiagendamento.exceptions.DadosNaoEncontradoException;
import com.rafael.apiagendamento.mappers.ProfissionalMapper;
import com.rafael.apiagendamento.mappers.UserMapper;
import com.rafael.apiagendamento.model.Profissional;
import com.rafael.apiagendamento.model.Role;
import com.rafael.apiagendamento.model.UserModel;
import com.rafael.apiagendamento.repository.ProfissionalRepository;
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
public class ProfissionalServiceTest {

    @Mock
    private ProfissionalRepository profissionalRepository;
    @Mock
    private ProfissionalMapper profissionalMapper;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private UserMapper userMapper;
    @InjectMocks
    private ProfissionalService profissionalService;

    private static final String EMAIL1 = "joao@email.com";
    private static  final String EMAIL2 = "pedro@gmail.com";

    private UserDetails usuarioLogado(String email, String role){
        return User.withUsername(email).password("senha").roles(role).build();
    }

    private Profissional profissionalSalvo(UUID id,String nome,String email){
        UserModel usuario = new UserModel(email,"senhaCriptografada", Role.PROFISSIONAL);
        usuario.setId(UUID.randomUUID());
        Profissional profissional = new Profissional(nome,"Barbeiro",usuario);
        profissional.setId(id);
        return profissional;
    }

    private ProfissionalResponse responseDe(Profissional profissional){
        UserModel usuario = profissional.getUsuario();
        return new ProfissionalResponse(profissional.getId(), profissional.getNome(), profissional.getEspecialidade(),
                new UserResponse(usuario.getId(), usuario.getEmail(), usuario.getRole()));
    }

    @Test
    void cadastrarProfissional(){
        CreateProfissionalRequest request = new CreateProfissionalRequest("João","Barbeiro",new CreateUserRequest(EMAIL1,"123456"));

        UserModel usuario = new UserModel(EMAIL1,"123456",null);
        Profissional profissional = new Profissional("João","Barbeiro",usuario);

        UserModel usuarioSalvo = new UserModel(EMAIL1,"senhaCriptografada",Role.PROFISSIONAL);
        usuarioSalvo.setId(UUID.randomUUID());

        Profissional profissionalSalvo = profissionalSalvo(UUID.randomUUID(),"João",EMAIL1);
        profissionalSalvo.setUsuario(usuarioSalvo);
        ProfissionalResponse responseEsperado = responseDe(profissionalSalvo);

        when(profissionalMapper.toEntityCreate(request)).thenReturn(profissional);
        when(passwordEncoder.encode("123456")).thenReturn("senhaCriptografada");
        when(userRepository.existsByEmail(EMAIL1)).thenReturn(false);
        when(userRepository.save(usuario)).thenReturn(usuarioSalvo);
        when(profissionalRepository.save(profissional)).thenReturn(profissionalSalvo);
        when(profissionalMapper.toResponse(profissionalSalvo)).thenReturn(responseEsperado);

        ProfissionalResponse resultado = profissionalService.create(request);

        assertEquals(responseEsperado,resultado);
        assertEquals(Role.PROFISSIONAL, usuario.getRole());
        assertEquals("senhaCriptografada", usuario.getSenha());

        assertSame(usuarioSalvo, profissional.getUsuario());

        verify(passwordEncoder).encode("123456");
        verify(userRepository).existsByEmail(EMAIL1);
        verify(userRepository).save(usuario);
        verify(profissionalRepository).save(profissional);
        verify(profissionalMapper).toResponse(profissionalSalvo);
    }

    @Test
    void cadastrarProfissionalComEmailExistente(){
        CreateProfissionalRequest request = new CreateProfissionalRequest("João","Barbeiro",new CreateUserRequest(EMAIL1,"123456"));
        Profissional profissional = new Profissional("João","Barbeiro",new UserModel(EMAIL1,"123456",null));

        when(profissionalMapper.toEntityCreate(request)).thenReturn(profissional);
        when(userRepository.existsByEmail(EMAIL1)).thenReturn(true);

        assertThrows(ConflitoException.class, ()-> profissionalService.create(request));

        verify(userRepository).existsByEmail(EMAIL1);
        verify(userRepository, never()).save(any());
        verifyNoInteractions(profissionalRepository);
        verify(profissionalMapper, never()).toResponse(any());
        verifyNoInteractions(passwordEncoder);
    }


    @Test
    void buscarProfissionalPorIdSendoODono(){
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);
        ProfissionalResponse responseEsperado = responseDe(profissional);

        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));
        when(profissionalMapper.toResponse(profissional)).thenReturn(responseEsperado);

        ProfissionalResponse resultado = profissionalService.searchById(id, usuarioLogado(EMAIL1,"PROFISSIONAL"));

        assertEquals(responseEsperado,resultado);
        verify(profissionalRepository).findById(id);
        verify(profissionalMapper).toResponse(profissional);
    }

    @Test
    void buscarProfissionalPorIdComoAdmin(){
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);
        ProfissionalResponse responseEsperado = responseDe(profissional);

        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));
        when(profissionalMapper.toResponse(profissional)).thenReturn(responseEsperado);

        ProfissionalResponse resultado = profissionalService.searchById(id, usuarioLogado("admin@email.com","ADMIN"));

        assertEquals(responseEsperado,resultado);
    }

    @Test
    void buscarProfissionalPorIdComoCliente(){
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);
        ProfissionalResponse responseEsperado = responseDe(profissional);

        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));
        when(profissionalMapper.toResponse(profissional)).thenReturn(responseEsperado);

        ProfissionalResponse resultado = profissionalService.searchById(id, usuarioLogado("cliente@email.com","CLIENTE"));

        assertEquals(responseEsperado,resultado);
    }

    @Test
    void buscarProfissionalPorIdDeOutroProfissional(){
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);

        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));

        assertThrows(AccessDeniedException.class,
                ()-> profissionalService.searchById(id, usuarioLogado("outro@email.com","PROFISSIONAL")));

        verify(profissionalRepository).findById(id);
        verifyNoInteractions(profissionalMapper);
    }

    @Test
    void buscarProfissionalNaoEncontrado(){
        UUID id = UUID.randomUUID();

        when(profissionalRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(DadosNaoEncontradoException.class,
                ()-> profissionalService.searchById(id, usuarioLogado(EMAIL1,"PROFISSIONAL")));

        verify(profissionalRepository).findById(id);
        verifyNoInteractions(profissionalMapper);
    }

    @Test
    void atualizarProfissionalSendoODono(){
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);
        UpdateProfissionalRequest request = new UpdateProfissionalRequest("João Silva","Cabeleireiro",null);
        doAnswer(invocation -> {
            profissional.setNome(request.nome());
            profissional.setEspecialidade(request.especialidade());
            return null;
        }).when(profissionalMapper).updateEntity(request,profissional);
        ProfissionalResponse responseEsperado = new ProfissionalResponse(id, request.nome(), request.especialidade(), new UserResponse(profissional.getUsuario().getId(), profissional.getUsuario().getEmail(), profissional.getUsuario().getRole()));

        when(profissionalMapper.toResponse(profissional)).thenAnswer(invocation -> responseDe(profissional));
        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));

        ProfissionalResponse resultado = profissionalService.update(request,id,usuarioLogado(EMAIL1,"PROFISSIONAL"));

        assertEquals(responseEsperado,resultado);
        verify(profissionalRepository).findById(id);
        verify(profissionalMapper).updateEntity(request,profissional);
        verify(profissionalMapper).toResponse(profissional);
        verify(profissionalRepository, never()).save(any());
        // sem updateUserRequest, os dados do usuário não são tocados
        verifyNoInteractions(userRepository, userMapper, passwordEncoder);
    }

    @Test
    void atualizarProfissionalComoAdmin(){
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);
        UpdateProfissionalRequest request = new UpdateProfissionalRequest(null,"Cabeleireiro",null);
        doAnswer(invocation -> {
            profissional.setEspecialidade(request.especialidade());
            return null;
        }).when(profissionalMapper).updateEntity(request,profissional);
        ProfissionalResponse responseEsperado = new ProfissionalResponse(id, "João", "Cabeleireiro", new UserResponse(profissional.getUsuario().getId(), profissional.getUsuario().getEmail(), profissional.getUsuario().getRole()));

        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));
        when(profissionalMapper.toResponse(profissional)).thenAnswer(invocation -> responseDe(profissional));

        ProfissionalResponse resultado = profissionalService.update(request,id,usuarioLogado("admin@email.com","ADMIN"));

        assertEquals(responseEsperado,resultado);
        verify(profissionalMapper).updateEntity(request,profissional);
        verifyNoInteractions(userRepository, userMapper, passwordEncoder);
    }

    @Test
    void atualizarProfissionalComEmailESenha(){
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);
        UserModel usuario = profissional.getUsuario();
        UpdateUserRequest userRequest = new UpdateUserRequest(EMAIL2,"novaSenha123");
        UpdateProfissionalRequest request = new UpdateProfissionalRequest(null,null,userRequest);
        doAnswer(invocation -> {
            usuario.setEmail(userRequest.email());
            return null;
        }).when(userMapper).EntityUpdate(userRequest,usuario);
        ProfissionalResponse responseEsperado = new ProfissionalResponse(id, "João", "Barbeiro", new UserResponse(usuario.getId(), EMAIL2, Role.PROFISSIONAL));

        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));
        when(userRepository.existsByEmailAndIdNot(EMAIL2,usuario.getId())).thenReturn(false);
        when(passwordEncoder.encode("novaSenha123")).thenReturn("novaSenhaCriptografada");
        when(profissionalMapper.toResponse(profissional)).thenAnswer(invocation -> responseDe(profissional));

        ProfissionalResponse resultado = profissionalService.update(request,id,usuarioLogado(EMAIL1,"PROFISSIONAL"));

        assertEquals(responseEsperado,resultado);
        // a senha é criptografada a partir do request, e não da entidade
        assertEquals("novaSenhaCriptografada", usuario.getSenha());
        assertEquals(EMAIL2, usuario.getEmail());

        verify(userRepository).existsByEmailAndIdNot(EMAIL2,usuario.getId());
        verify(userMapper).EntityUpdate(userRequest,usuario);
        verify(passwordEncoder).encode("novaSenha123");
        verify(profissionalMapper).updateEntity(request,profissional);
        // a entidade é gerenciada: o @Transactional salva sozinho
        verify(userRepository, never()).save(any());
        verify(profissionalRepository, never()).save(any());
    }

    @Test
    void atualizarProfissionalSomenteSenha(){
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);
        UserModel usuario = profissional.getUsuario();
        UpdateUserRequest userRequest = new UpdateUserRequest(null,"novaSenha123");
        UpdateProfissionalRequest request = new UpdateProfissionalRequest(null,null,userRequest);

        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));
        when(passwordEncoder.encode("novaSenha123")).thenReturn("novaSenhaCriptografada");
        when(profissionalMapper.toResponse(profissional)).thenAnswer(invocation -> responseDe(profissional));

        profissionalService.update(request,id,usuarioLogado(EMAIL1,"PROFISSIONAL"));

        assertEquals("novaSenhaCriptografada", usuario.getSenha());
        assertEquals(EMAIL1, usuario.getEmail());
        // sem e-mail no request, não há conflito para checar
        verify(userRepository, never()).existsByEmailAndIdNot(any(),any());
        verify(userMapper).EntityUpdate(userRequest,usuario);
        verify(passwordEncoder).encode("novaSenha123");
    }

    @Test
    void atualizarProfissionalSomenteEmail(){
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);
        UserModel usuario = profissional.getUsuario();
        UpdateUserRequest userRequest = new UpdateUserRequest(EMAIL2,null);
        UpdateProfissionalRequest request = new UpdateProfissionalRequest(null,null,userRequest);

        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));
        when(userRepository.existsByEmailAndIdNot(EMAIL2,usuario.getId())).thenReturn(false);
        when(profissionalMapper.toResponse(profissional)).thenAnswer(invocation -> responseDe(profissional));

        profissionalService.update(request,id,usuarioLogado(EMAIL1,"PROFISSIONAL"));

        // sem senha no request, a senha atual é mantida
        assertEquals("senhaCriptografada", usuario.getSenha());
        verify(userRepository).existsByEmailAndIdNot(EMAIL2,usuario.getId());
        verify(userMapper).EntityUpdate(userRequest,usuario);
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void atualizarProfissionalComEmailNormalizado(){
        // o record UpdateUserRequest faz trim + lowercase no e-mail
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);
        UserModel usuario = profissional.getUsuario();
        UpdateUserRequest userRequest = new UpdateUserRequest("  Pedro@Gmail.COM ",null);
        UpdateProfissionalRequest request = new UpdateProfissionalRequest(null,null,userRequest);

        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));
        when(userRepository.existsByEmailAndIdNot(EMAIL2,usuario.getId())).thenReturn(true);

        assertThrows(ConflitoException.class,
                ()-> profissionalService.update(request,id,usuarioLogado(EMAIL1,"PROFISSIONAL")));

        verify(userRepository).existsByEmailAndIdNot(EMAIL2,usuario.getId());
    }

    @Test
    void atualizarProfissionalComEmailDeOutroUsuario(){
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);
        UserModel usuario = profissional.getUsuario();
        UpdateUserRequest userRequest = new UpdateUserRequest(EMAIL2,"novaSenha123");
        UpdateProfissionalRequest request = new UpdateProfissionalRequest("João Silva",null,userRequest);

        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));
        when(userRepository.existsByEmailAndIdNot(EMAIL2,usuario.getId())).thenReturn(true);

        assertThrows(ConflitoException.class,
                ()-> profissionalService.update(request,id,usuarioLogado(EMAIL1,"PROFISSIONAL")));

        verify(userRepository).existsByEmailAndIdNot(EMAIL2,usuario.getId());
        verifyNoInteractions(userMapper, passwordEncoder, profissionalMapper);
        // nada foi alterado
        assertEquals(EMAIL1, usuario.getEmail());
        assertEquals("senhaCriptografada", usuario.getSenha());
        assertEquals("João", profissional.getNome());
    }

    @Test
    void atualizarProfissionalDeOutroProfissional(){
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);
        UpdateProfissionalRequest request = new UpdateProfissionalRequest("João Silva","Cabeleireiro",
                new UpdateUserRequest(EMAIL2,"novaSenha123"));

        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));

        assertThrows(AccessDeniedException.class,
                ()-> profissionalService.update(request,id,usuarioLogado("outro@email.com","PROFISSIONAL")));

        verify(profissionalMapper, never()).updateEntity(any(),any());
        verify(profissionalMapper, never()).toResponse(any());
        verifyNoInteractions(userRepository, userMapper, passwordEncoder);
    }

    @Test
    void atualizarProfissionalNaoEncontrado(){
        UUID id = UUID.randomUUID();
        UpdateProfissionalRequest request = new UpdateProfissionalRequest("João Silva","Cabeleireiro",null);

        when(profissionalRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(DadosNaoEncontradoException.class,
                ()-> profissionalService.update(request,id,usuarioLogado(EMAIL1,"PROFISSIONAL")));

        verify(profissionalRepository).findById(id);
        verifyNoInteractions(profissionalMapper, userRepository, userMapper, passwordEncoder);
    }

    @Test
    void deletarProfissionalEncontrado(){
        UUID id = UUID.randomUUID();
        Profissional profissional = profissionalSalvo(id,"João",EMAIL1);

        when(profissionalRepository.findById(id)).thenReturn(Optional.of(profissional));

        profissionalService.delete(id);

        verify(profissionalRepository).findById(id);
        verify(profissionalRepository).delete(profissional);
    }

    @Test
    void deletarProfissionalNaoEncontrado(){
        UUID id = UUID.randomUUID();

        when(profissionalRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(DadosNaoEncontradoException.class, ()-> profissionalService.delete(id));

        verify(profissionalRepository).findById(id);
        verify(profissionalRepository, never()).delete(any(Profissional.class));
    }
    @Test
    void buscarProfissionaisComFiltros(){
        Integer numeroPagina = 0;
        Integer tamanhoPagina = 5;
        Pageable pageable = PageRequest.of(numeroPagina,tamanhoPagina,Sort.by("nome").ascending());

        Profissional profissional1 = profissionalSalvo(UUID.randomUUID(),"João",EMAIL1);
        Profissional profissional2 = profissionalSalvo(UUID.randomUUID(),"Pedro",EMAIL2);

        ProfissionalResponse response1 = responseDe(profissional1);
        ProfissionalResponse response2 = responseDe(profissional2);

        Page<Profissional> pagina = new PageImpl<>(List.of(profissional1,profissional2),pageable,2);

        when(profissionalRepository.findAll(any(Specification.class),eq(pageable))).thenReturn(pagina);
        when(profissionalMapper.toResponse(profissional1)).thenReturn(response1);
        when(profissionalMapper.toResponse(profissional2)).thenReturn(response2);

        Page<ProfissionalResponse> resultado = profissionalService.searchSpecs(null,"barb",null,numeroPagina,tamanhoPagina);

        assertEquals(new PageImpl<>(List.of(response1,response2),pageable,2), resultado);
        verify(profissionalRepository).findAll(any(Specification.class),eq(pageable));
        verify(profissionalMapper).toResponse(profissional1);
        verify(profissionalMapper).toResponse(profissional2);
    }

    @Test
    void buscarProfissionaisSemFiltrosESemResultado(){
        Integer numeroPagina = 0;
        Integer tamanhoPagina = 5;
        Pageable pageable = PageRequest.of(numeroPagina,tamanhoPagina,Sort.by("nome").ascending());

        when(profissionalRepository.findAll(any(Specification.class),eq(pageable))).thenReturn(Page.empty(pageable));

        Page<ProfissionalResponse> resultado = profissionalService.searchSpecs(null," ","",numeroPagina,tamanhoPagina);

        assertTrue(resultado.isEmpty());
        verify(profissionalRepository).findAll(any(Specification.class),eq(pageable));
        verifyNoInteractions(profissionalMapper);
    }
}

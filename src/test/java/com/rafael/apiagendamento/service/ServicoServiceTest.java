package com.rafael.apiagendamento.service;

import com.rafael.apiagendamento.dto.servico.CreateServicoRequest;
import com.rafael.apiagendamento.dto.servico.ServicoResponse;
import com.rafael.apiagendamento.dto.servico.UpdateServicoRequest;
import com.rafael.apiagendamento.exceptions.DadosNaoEncontradoException;
import com.rafael.apiagendamento.mappers.ServicoMapper;
import com.rafael.apiagendamento.model.Servico;
import com.rafael.apiagendamento.repository.ServicoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
public class ServicoServiceTest {

    @Mock
    private ServicoRepository servicoRepository;
    @Mock
    private ServicoMapper servicoMapper;
    @InjectMocks
    private ServicoService servicoService;

    @Test
    void cadastrarServico(){
        CreateServicoRequest createServicoRequest = new CreateServicoRequest("Corte de cabelo",30,new BigDecimal("45.00"));

        UUID id = UUID.randomUUID();
        Servico servico = new Servico("Corte de cabelo",30,new BigDecimal("45.00"));

        Servico servicoSalvo = new Servico(
                "Corte de cabelo",
                30,
                new BigDecimal("45.00")
        );
        servicoSalvo.setId(id);

        ServicoResponse responsEsperado = new ServicoResponse(id,"Corte de cabelo",30, new BigDecimal("45.00"));

        when(servicoMapper.toEntityCreate(createServicoRequest)).thenReturn(servico);
        when(servicoRepository.save(servico)).thenReturn(servicoSalvo);
        when(servicoMapper.toResponse(servicoSalvo)).thenReturn(responsEsperado);

        ServicoResponse resultado = servicoService.create(createServicoRequest);

        assertEquals(responsEsperado,resultado);

        verify(servicoRepository).save(servico);
        verify(servicoMapper).toResponse(servicoSalvo);
        verify(servicoMapper).toEntityCreate(createServicoRequest);
    }

    @Test
    void buscarServicoPorId(){
        UUID id = UUID.randomUUID();
        Servico servico = new Servico("Corte de cabelo",30,new BigDecimal("45.00"));
        servico.setId(id);

        ServicoResponse responseEsperado = new ServicoResponse(id,"Corte de cabelo",30, new BigDecimal("45.00"));

        when(servicoRepository.findById(id)).thenReturn(Optional.of(servico));
        when(servicoMapper.toResponse(servico)).thenReturn(responseEsperado);

        ServicoResponse resultado = servicoService.searchById(id);

        assertEquals(responseEsperado,resultado);

        verify(servicoRepository).findById(id);
        verify(servicoMapper).toResponse(servico);
    }
    @Test
    void buscarServicoNaoSalvo(){
        UUID id = UUID.randomUUID();

        when(servicoRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(DadosNaoEncontradoException.class,()-> servicoService.searchById(id));

        verify(servicoRepository).findById(id);

        verifyNoInteractions(servicoMapper);
    }

    @Test
    void deletarServicoEncontrado(){
        UUID id  = UUID.randomUUID();
        Servico servico = new Servico("Corte de cabelo",30,new BigDecimal("45.00"));
        servico.setId(id);

        when(servicoRepository.findById(id)).thenReturn(Optional.of(servico));

        servicoService.delete(id);

        verify(servicoRepository).findById(id);
        verify(servicoRepository).delete(servico);
    }
    @Test
    void deletarServicoNaoEncontrado(){
        UUID id  = UUID.randomUUID();
        when(servicoRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(DadosNaoEncontradoException.class,()-> servicoService.delete(id));

        verify(servicoRepository).findById(id);
        verify(servicoRepository, never()).delete(any(Servico.class));
    }

    @Test
    void atualizarServicoEncontrado(){
        UUID id = UUID.randomUUID();
        Servico servico = new Servico("Corte de cabelo",30,new BigDecimal("45.00"));
        servico.setId(id);

        UpdateServicoRequest updateServicoRequest = new UpdateServicoRequest("Corte de cabelo e barba",50,new BigDecimal("70.00"));

        ServicoResponse responseEsperado = new ServicoResponse(id,"Corte de cabelo e barba",50,new BigDecimal("70.00"));

        when(servicoRepository.findById(id)).thenReturn(Optional.of(servico));
        when(servicoMapper.toResponse(servico)).thenReturn(responseEsperado);

        ServicoResponse resultado = servicoService.update(updateServicoRequest,id);

        assertEquals(responseEsperado,resultado);

        verify(servicoRepository).findById(id);
        verify(servicoMapper).updateEntity(updateServicoRequest,servico);
        verify(servicoMapper).toResponse(servico);
        verify(servicoRepository, never()).save(any(Servico.class));
    }

    @Test
    void atualizarServicoNaoEncontrado(){
        UUID id = UUID.randomUUID();
        UpdateServicoRequest updateServicoRequest = new UpdateServicoRequest("Corte de cabelo e barba",50,new BigDecimal("70.00"));

        when(servicoRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(DadosNaoEncontradoException.class,()-> servicoService.update(updateServicoRequest,id));

        verify(servicoRepository).findById(id);
        verifyNoInteractions(servicoMapper);
    }

    @Test
    void buscandoTodosServicosSemResultado(){
        Integer numeroPagina = 0;
        Integer tamanhoPagina = 5;

        Pageable pageable = PageRequest.of(numeroPagina, tamanhoPagina, Sort.by("descricao").ascending());

        when(servicoRepository.findAll(pageable)).thenReturn(Page.empty(pageable));

        Page<ServicoResponse> resultado = servicoService.servicoAll(numeroPagina, tamanhoPagina);

        assertTrue(resultado.isEmpty());
        assertEquals(0, resultado.getTotalElements());

        verify(servicoRepository).findAll(pageable);
        verifyNoInteractions(servicoMapper);
    }

    @Test
    void  buscandoTodosServicos(){

        // Arrange
        Integer numeroPagina = 0;
        Integer tamanhoPagina = 5;

        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();

        Pageable pageable = PageRequest.of(numeroPagina, tamanhoPagina, Sort.by("descricao").ascending());

        Servico servico1 = new Servico("Corte de cabelo apenas na tesoura", 35, new BigDecimal("50.00"));

        Servico servico2 = new Servico("Corte de cabelo", 30, new BigDecimal("45.00"));

        servico1.setId(id1);
        servico2.setId(id2);

        List<Servico> servicos = List.of(servico2, servico1);

        Page<Servico> pagemock = new PageImpl<>(servicos, pageable, servicos.size());

        ServicoResponse responsEsperado1 = new ServicoResponse(id1, "Corte de cabelo apenas na tesoura", 35, new BigDecimal("50.00"));

        ServicoResponse responsEsperado2 = new ServicoResponse(id2, "Corte de cabelo", 30, new BigDecimal("45.00"));

        List<ServicoResponse> servicosResponse = List.of(responsEsperado2, responsEsperado1);

        Page<ServicoResponse> pagemockResponse = new PageImpl<>(servicosResponse, pageable, servicos.size());

        when(servicoRepository.findAll(pageable)).thenReturn(pagemock);

        when(servicoMapper.toResponse(servico1)).thenReturn(responsEsperado1);

        when(servicoMapper.toResponse(servico2)).thenReturn(responsEsperado2);

        // Act
        Page<ServicoResponse> resultado = servicoService.servicoAll(numeroPagina, tamanhoPagina);

        // Assert
        assertEquals(pagemockResponse, resultado);

        verify(servicoRepository).findAll(pageable);
        verify(servicoMapper).toResponse(servico1);
        verify(servicoMapper).toResponse(servico2);


    }



}



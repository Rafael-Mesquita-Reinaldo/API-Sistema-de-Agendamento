package com.rafael.apiagendamento.validator;

import com.rafael.apiagendamento.exceptions.DataHoraExeception;
import com.rafael.apiagendamento.model.Agendamento;

import java.time.LocalDateTime;

public class ValidadorDataHora implements Validador{
    @Override
    public void validar(Agendamento agendamento) {
        LocalDateTime dataHora = LocalDateTime.of(agendamento.getData(),agendamento.getHoraInicio());
        if (dataHora.isBefore(LocalDateTime.now())){
            throw new DataHoraExeception("Não é possível agendar em um horário passado");
        }
    }
}

package br.com.petshop.dashboard.dto;

import java.math.BigDecimal;
import java.time.*;
import java.util.Map;
import br.com.petshop.agendamento.model.SituacaoAgendamento;

public record ResumoResposta(LocalDate data, String fusoHorario, Instant atualizadoEm,
        long tutoresAtivos, long petsAtivos, Map<SituacaoAgendamento, Long> agendamentos,
        long ocupacaoAtual, int capacidadeSimultanea, BigDecimal faturamentoDia) { }

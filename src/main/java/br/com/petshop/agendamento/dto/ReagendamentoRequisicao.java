package br.com.petshop.agendamento.dto;

import java.time.OffsetDateTime;
import jakarta.validation.constraints.NotNull;

public record ReagendamentoRequisicao(@NotNull OffsetDateTime dataHora) { }

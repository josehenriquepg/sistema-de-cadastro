package br.com.petshop.agendamento.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import jakarta.validation.constraints.*;

public record AgendamentoRequisicao(
        @NotNull UUID petId,
        @NotNull UUID servicoId,
        @NotNull OffsetDateTime dataHora,
        @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal valorCobrado) { }

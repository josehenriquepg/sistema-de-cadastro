package br.com.petshop.servico.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public record ServicoRequisicao(
        @NotBlank @Size(max = 120) String nome,
        @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal preco,
        @NotNull @Min(1) @Max(1440) Integer duracaoMinutos) {
    public ServicoRequisicao { nome = nome == null ? null : nome.strip(); }
}

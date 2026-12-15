package br.com.petshop.pet.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import jakarta.validation.constraints.*;

public record PetRequisicao(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Size(max = 60) String especie,
        @Size(max = 120) String raca,
        @PastOrPresent LocalDate dataNascimento,
        @Positive @Digits(integer = 5, fraction = 3) BigDecimal peso,
        @Size(max = 2000) String observacoes,
        @NotNull UUID tutorId) {
    public PetRequisicao {
        nome = nome == null ? null : nome.strip();
        especie = especie == null ? null : especie.strip();
        raca = raca == null ? null : raca.strip();
        observacoes = observacoes == null ? null : observacoes.strip();
    }
}

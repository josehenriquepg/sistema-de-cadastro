package br.com.petshop.seguranca.dto;

import jakarta.validation.constraints.*;

public record SenhaRequisicao(@NotBlank @Size(max = 128) String senhaAtual,
        @NotBlank @Size(min = 12, max = 128) String novaSenha) {
    @Override public String toString() { return "SenhaRequisicao[credenciais protegidas]"; }
}

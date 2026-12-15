package br.com.petshop.tutor.dto;

import jakarta.validation.constraints.*;

public record TutorRequisicao(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Size(max = 30) @Pattern(regexp = "[+()0-9 .-]*[0-9][+()0-9 .-]*", message = "Informe um telefone válido") String telefone,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 500) String endereco) {
    public TutorRequisicao {
        nome = nome == null ? null : nome.strip();
        telefone = telefone == null ? null : telefone.strip();
        email = email == null ? null : email.strip();
        endereco = endereco == null ? null : endereco.strip();
    }
}

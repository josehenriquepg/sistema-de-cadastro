package br.com.petshop.usuario.dto;

import java.util.Locale;
import jakarta.validation.constraints.*;
import br.com.petshop.usuario.model.Perfil;

public record UsuarioRequisicao(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 12, max = 128) String senha,
        @NotNull Perfil perfil) {
    public UsuarioRequisicao {
        nome = nome == null ? null : nome.strip();
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
    @Override public String toString() { return "UsuarioRequisicao[credenciais protegidas]"; }
}

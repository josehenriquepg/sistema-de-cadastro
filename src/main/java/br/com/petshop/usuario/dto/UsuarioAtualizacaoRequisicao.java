package br.com.petshop.usuario.dto;

import java.util.Locale;
import jakarta.validation.constraints.*;
import br.com.petshop.usuario.model.Perfil;

public record UsuarioAtualizacaoRequisicao(@NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 254) String email, @NotNull Perfil perfil) {
    public UsuarioAtualizacaoRequisicao {
        nome = nome == null ? null : nome.strip();
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}

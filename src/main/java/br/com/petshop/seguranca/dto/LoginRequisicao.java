package br.com.petshop.seguranca.dto;

import java.util.Locale;
import jakarta.validation.constraints.*;

public record LoginRequisicao(@NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 128) String senha) {
    public LoginRequisicao { email = email == null ? null : email.strip().toLowerCase(Locale.ROOT); }
    @Override public String toString() { return "LoginRequisicao[credenciais protegidas]"; }
}

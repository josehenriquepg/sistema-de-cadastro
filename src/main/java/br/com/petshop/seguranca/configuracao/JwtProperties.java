package br.com.petshop.seguranca.configuracao;

import jakarta.validation.constraints.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("petshop.seguranca.jwt")
public record JwtProperties(@NotBlank String segredo, @NotBlank String emissor,
        @NotBlank String audiencia, @Min(1) @Max(60) int expiracaoMinutos) {
    @Override public String toString() { return "JwtProperties[segredo protegido]"; }
}

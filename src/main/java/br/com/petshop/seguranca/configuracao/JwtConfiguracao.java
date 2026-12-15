package br.com.petshop.seguranca.configuracao;

import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.context.annotation.*;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

@Configuration
public class JwtConfiguracao {
    @Bean
    SecretKey chaveJwt(JwtProperties properties) {
        byte[] bytes;
        try { bytes = Base64.getDecoder().decode(properties.segredo()); }
        catch (IllegalArgumentException ex) { throw new IllegalStateException("JWT_SECRET deve conter Base64 válido."); }
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET deve representar pelo menos 32 bytes aleatórios.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
    @Bean
    JwtEncoder jwtEncoder(SecretKey chaveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chaveJwt));
    }
    @Bean
    JwtDecoder jwtDecoder(SecretKey chaveJwt, JwtProperties properties) {
        var decoder = NimbusJwtDecoder.withSecretKey(chaveJwt).macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> contrato = jwt -> {
            if (jwt.getExpiresAt() == null || jwt.getIssuedAt() == null || jwt.getSubject() == null
                    || jwt.getAudience() == null || !jwt.getAudience().contains(properties.audiencia())) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Token inválido.", null));
            }
            return OAuth2TokenValidatorResult.success();
        };
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(properties.emissor()), contrato));
        return decoder;
    }
}

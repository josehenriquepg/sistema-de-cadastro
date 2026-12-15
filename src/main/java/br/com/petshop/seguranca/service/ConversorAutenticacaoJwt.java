package br.com.petshop.seguranca.service;

import java.util.*;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import br.com.petshop.usuario.repository.UsuarioRepository;

@Component
public class ConversorAutenticacaoJwt implements Converter<Jwt, AbstractAuthenticationToken> {
    private final UsuarioRepository repository;
    public ConversorAutenticacaoJwt(UsuarioRepository repository) { this.repository = repository; }

    @Override
    @Transactional(readOnly = true)
    public AbstractAuthenticationToken convert(Jwt jwt) {
        UUID id;
        try { id = UUID.fromString(jwt.getSubject()); }
        catch (IllegalArgumentException ex) { throw new InvalidBearerTokenException("Token inválido."); }
        var usuario = repository.findById(id)
                .orElseThrow(() -> new InvalidBearerTokenException("Token inválido."));
        Object versao = jwt.getClaim("versao");
        if (!usuario.isAtivo() || !(versao instanceof Number numero)
                || numero.longValue() != usuario.getVersaoToken()) {
            throw new InvalidBearerTokenException("Token revogado.");
        }
        // Permissões vêm do cadastro atual, não de um perfil desatualizado no token.
        return new JwtAuthenticationToken(jwt,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getPerfil().name())), id.toString());
    }
}

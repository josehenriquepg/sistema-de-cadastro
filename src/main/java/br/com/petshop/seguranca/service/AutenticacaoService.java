package br.com.petshop.seguranca.service;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.petshop.seguranca.configuracao.JwtProperties;
import br.com.petshop.seguranca.dto.*;
import br.com.petshop.usuario.dto.UsuarioResposta;
import br.com.petshop.usuario.model.Usuario;
import br.com.petshop.usuario.repository.UsuarioRepository;

@Service
@Transactional(readOnly = true)
public class AutenticacaoService {
    private final UsuarioRepository repository;
    private final PasswordEncoder senhas;
    private final JwtEncoder encoder;
    private final JwtProperties properties;
    private final Clock relogio;
    private final String hashSimulado;

    public AutenticacaoService(UsuarioRepository repository, PasswordEncoder senhas,
            JwtEncoder encoder, JwtProperties properties, Clock relogio) {
        this.repository = repository;
        this.senhas = senhas;
        this.encoder = encoder;
        this.properties = properties;
        this.relogio = relogio;
        this.hashSimulado = senhas.encode(UUID.randomUUID().toString());
    }
    public TokenResposta login(LoginRequisicao dados) {
        var usuario = repository.findByEmail(dados.email()).orElse(null);
        boolean correta = senhas.matches(dados.senha(), usuario == null ? hashSimulado : usuario.getSenhaHash());
        if (usuario == null || !correta || !usuario.isAtivo()) {
            throw new BadCredentialsException("E-mail ou senha inválidos.");
        }
        var agora = relogio.instant().truncatedTo(ChronoUnit.SECONDS);
        var expira = agora.plus(properties.expiracaoMinutos(), ChronoUnit.MINUTES);
        var claims = JwtClaimsSet.builder().issuer(properties.emissor()).subject(usuario.getId().toString())
                .audience(List.of(properties.audiencia())).issuedAt(agora).notBefore(agora).expiresAt(expira)
                .id(UUID.randomUUID().toString()).claim("versao", usuario.getVersaoToken()).build();
        var token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        return new TokenResposta(token.getTokenValue(), "Bearer", expira);
    }
    public UsuarioResposta consultar(UUID id) {
        return UsuarioResposta.de(repository.findById(id).filter(Usuario::isAtivo)
                .orElseThrow(() -> new BadCredentialsException("Usuário inativo ou inexistente.")));
    }
    @Transactional
    public void alterarSenha(UUID id, SenhaRequisicao dados) {
        var usuario = ativoParaAlteracao(id);
        if (!senhas.matches(dados.senhaAtual(), usuario.getSenhaHash())) {
            throw new BadCredentialsException("Senha atual inválida.");
        }
        usuario.alterarSenha(senhas.encode(dados.novaSenha()));
    }
    @Transactional
    public void sair(UUID id) { ativoParaAlteracao(id).revogarTokens(); }

    private Usuario ativoParaAlteracao(UUID id) {
        return repository.buscarParaAlteracao(id).filter(Usuario::isAtivo)
                .orElseThrow(() -> new BadCredentialsException("Usuário inativo ou inexistente."));
    }
}

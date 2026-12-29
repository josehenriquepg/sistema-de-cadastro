package br.com.petshop.seguranca;

import java.time.Clock;
import java.util.*;
import jakarta.validation.Validation;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.MockServletContext;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.http.MediaType;
import br.com.petshop.seguranca.configuracao.*;
import br.com.petshop.seguranca.service.*;
import br.com.petshop.seguranca.controller.AutenticacaoController;
import br.com.petshop.seguranca.dto.LoginRequisicao;
import br.com.petshop.usuario.controller.UsuarioController;
import br.com.petshop.usuario.dto.UsuarioRequisicao;
import br.com.petshop.usuario.model.*;
import br.com.petshop.usuario.repository.UsuarioRepository;
import br.com.petshop.usuario.service.UsuarioService;
import br.com.petshop.servico.controller.ServicoController;
import br.com.petshop.servico.service.ServicoService;
import br.com.petshop.compartilhado.erro.TratamentoGlobalErros;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

class SegurancaHttpTest {
    private static AnnotationConfigWebApplicationContext contexto;
    private static MockMvc mvc;
    private static UsuarioRepository repository;
    private static PasswordEncoder encoder;
    private Usuario admin;
    private Usuario atendente;
    private final String senha = UUID.randomUUID().toString();
    @BeforeAll static void iniciar() {
        contexto = new AnnotationConfigWebApplicationContext();
        contexto.setServletContext(new MockServletContext());
        contexto.register(Config.class);
        contexto.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        repository = contexto.getBean(UsuarioRepository.class);
        encoder = contexto.getBean(PasswordEncoder.class);
    }
    @AfterAll static void fechar() { if (contexto != null) contexto.close(); }
    @BeforeEach void dados() {
        reset(repository);
        admin = usuario("admin@teste.local", Perfil.ADMIN);
        atendente = usuario("atendente@teste.local", Perfil.ATENDENTE);
        when(repository.bloquearCadastro()).thenReturn(1);
    }
    private Usuario usuario(String email, Perfil perfil) {
        var u = new Usuario(new UsuarioRequisicao("É", email, senha, perfil), encoder.encode(senha));
        ReflectionTestUtils.setField(u, "id", UUID.randomUUID());
        when(repository.findByEmail(email)).thenReturn(Optional.of(u));
        when(repository.findById(u.getId())).thenReturn(Optional.of(u));
        when(repository.buscarParaAlteracao(u.getId())).thenReturn(Optional.of(u));
        return u;
    }
    private String token(Usuario u) {
        return contexto.getBean(AutenticacaoService.class).login(new LoginRequisicao(u.getEmail(), senha)).token();
    }
    @Test void loginUsaPbkdf2EEmiteToken() throws Exception {
        assertThat(admin.getSenhaHash()).startsWith("{pbkdf2@SpringSecurity_v5_8}").doesNotContain(senha);
        mvc.perform(post("/api/v1/autenticacao/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@teste.local\",\"senha\":\"" + senha + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.tipo").value("Bearer")).andExpect(jsonPath("$.senhaHash").doesNotExist());
    }
    @Test void credenciaisInvalidasRetornam401() throws Exception {
        mvc.perform(post("/api/v1/autenticacao/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@teste.local\",\"senha\":\"incorreta\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/autenticacao/me")).andExpect(status().isUnauthorized());
    }
    @Test void atendenteNaoGerenciaUsuariosNemServicos() throws Exception {
        String token = token(atendente);
        mvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/servicos").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Banho\",\"preco\":10,\"duracaoMinutos\":30}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/servicos").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }
    @Test void administradorPodeConsultarUsuarios() throws Exception {
        when(repository.findAll(any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(org.springframework.data.domain.Page.empty());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", "Bearer " + token(admin))).andExpect(status().isOk());
    }
    @Test void logoutRevogaTodosOsTokens() throws Exception {
        var primeiro = token(admin);
        var segundo = token(admin);
        mvc.perform(post("/api/v1/autenticacao/sair").header("Authorization", "Bearer " + primeiro))
                .andExpect(status().isNoContent());
        for (var token : List.of(primeiro, segundo)) {
            mvc.perform(get("/api/v1/autenticacao/me").header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized());
        }
    }
    @Test void trocaSenhaRevogaTokenEExigeNovaCredencial() throws Exception {
        var token = token(admin);
        var nova = UUID.randomUUID().toString();
        mvc.perform(patch("/api/v1/autenticacao/senha").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"senhaAtual\":\"" + senha + "\",\"novaSenha\":\"" + nova + "\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/autenticacao/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        assertThat(encoder.matches(nova, admin.getSenhaHash())).isTrue();
        assertThatThrownBy(() -> contexto.getBean(AutenticacaoService.class)
                .login(new LoginRequisicao(admin.getEmail(), senha)))
                .isInstanceOf(org.springframework.security.authentication.BadCredentialsException.class);
    }
    @Test void desativacaoRevogaToken() throws Exception {
        var token = token(atendente);
        atendente.desativar();
        mvc.perform(get("/api/v1/autenticacao/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }
    @Test void corsPermiteOrigensLocaisERejeitaOutra() throws Exception {
        for (var origin : List.of("http://localhost:5173", "http://localhost:3000")) {
            mvc.perform(options("/api/v1/autenticacao/senha").header("Origin", origin)
                    .header("Access-Control-Request-Method", "PATCH")
                    .header("Access-Control-Request-Headers", "authorization,content-type"))
                    .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", origin));
        }
        mvc.perform(options("/api/v1/usuarios").header("Origin", "https://externo.example")
                .header("Access-Control-Request-Method", "GET")).andExpect(status().isForbidden());
    }
    @Test void bootstrapExigeVariaveisSemExporSenhas() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            assertThatThrownBy(() -> contexto.getBean(UsuarioService.class)
                    .inicializarAdministrador(new MockEnvironment(), factory.getValidator()))
                    .isInstanceOf(IllegalStateException.class).hasMessageContaining("ADMIN_EMAIL");
        }
    }
    @Test void editarUsuarioRevogaOsTokensAnteriores() throws Exception {
        var antigo = token(atendente);
        mvc.perform(put("/api/v1/usuarios/" + atendente.getId()).header("Authorization", "Bearer " + token(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Ana\",\"email\":\"atendente@teste.local\",\"perfil\":\"ATENDENTE\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Ana"));
        mvc.perform(get("/api/v1/autenticacao/me").header("Authorization", "Bearer " + antigo))
                .andExpect(status().isUnauthorized());
    }
    @Test void administradorNaoRemoveSeuProprioPerfil() throws Exception {
        mvc.perform(put("/api/v1/usuarios/" + admin.getId()).header("Authorization", "Bearer " + token(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Admin\",\"email\":\"admin@teste.local\",\"perfil\":\"ATENDENTE\"}"))
                .andExpect(status().isConflict());
        assertThat(admin.getPerfil()).isEqualTo(Perfil.ADMIN);
    }
    @Test void rejeitaTokenExpiradoOuDestinadoAOutraApi() throws Exception {
        var emissor = contexto.getBean(org.springframework.security.oauth2.jwt.JwtEncoder.class);
        for (boolean expirado : List.of(true, false)) {
            var agora = java.time.Instant.now();
            var claims = org.springframework.security.oauth2.jwt.JwtClaimsSet.builder().issuer("petshop")
                    .subject(admin.getId().toString()).issuedAt(agora.minusSeconds(300))
                    .expiresAt(expirado ? agora.minusSeconds(120) : agora.plusSeconds(300))
                    .audience(List.of(expirado ? "petshop-api" : "outra-api")).claim("versao", 0L).build();
            var jwt = emissor.encode(org.springframework.security.oauth2.jwt.JwtEncoderParameters.from(
                    org.springframework.security.oauth2.jwt.JwsHeader.with(
                            org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build(), claims));
            mvc.perform(get("/api/v1/autenticacao/me").header("Authorization", "Bearer " + jwt.getTokenValue()))
                    .andExpect(status().isUnauthorized());
        }
    }
    @Configuration @EnableWebMvc @EnableWebSecurity
    @Import({SegurancaConfiguracao.class, JwtConfiguracao.class, ErrosSeguranca.class,
            ConversorAutenticacaoJwt.class, AutenticacaoService.class, AutenticacaoController.class,
            UsuarioService.class, UsuarioController.class, ServicoController.class, TratamentoGlobalErros.class})
    static class Config {
        @Bean UsuarioRepository usuarios() { return mock(UsuarioRepository.class); }
        @Bean ServicoService servicos() { return mock(ServicoService.class); }
        @Bean Clock relogio() { return Clock.systemUTC(); }
        @Bean JwtProperties jwtProperties() {
            byte[] bytes = new byte[32];
            new java.security.SecureRandom().nextBytes(bytes);
            return new JwtProperties(Base64.getEncoder().encodeToString(bytes), "petshop", "petshop-api", 15);
        }
    }
}

package br.com.petshop;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
class InfraestruturaIT {
    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18.1");

    private static ConfigurableApplicationContext contexto;
    private static int porta;
    private static String token;

    // Spring Framework 7 usa APIs do JUnit 6 em SpringExtension.
    // Iniciamos a aplicação real diretamente para manter JUnit 5.
    @BeforeAll
    static void iniciarAplicacao() {
        var bytes = new byte[32];
        new java.security.SecureRandom().nextBytes(bytes);
        var senha = java.util.UUID.randomUUID().toString();
        contexto = SpringApplication.run(PetshopApplication.class,
                "--server.port=0",
                "--petshop.seguranca.jwt.segredo=" + java.util.Base64.getEncoder().encodeToString(bytes),
                "--ADMIN_NOME=Administrador",
                "--ADMIN_EMAIL=admin@teste.local",
                "--ADMIN_SENHA=" + senha,
                "--spring.datasource.url=" + POSTGRES.getJdbcUrl(),
                "--spring.datasource.username=" + POSTGRES.getUsername(),
                "--spring.datasource.password=" + POSTGRES.getPassword());
        porta = Integer.parseInt(contexto.getEnvironment().getRequiredProperty("local.server.port"));
        token = contexto.getBean(br.com.petshop.seguranca.service.AutenticacaoService.class)
                .login(new br.com.petshop.seguranca.dto.LoginRequisicao("admin@teste.local", senha)).token();
    }

    @AfterAll
    static void encerrarAplicacao() {
        if (contexto != null) {
            contexto.close();
        }
    }

    @Test
    void aplicaMigracaoSemPendencias() {
        var flyway = contexto.getBean(Flyway.class);
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("4");
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
    }

    @Test
    void preservaVinculosAoDesativarEFiltraPaginacao() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var tutor = requisicao(client, "POST", "/api/v1/tutores",
                    "{\"nome\":\"É\",\"telefone\":\"11999991234\",\"email\":\"a@exemplo.com\",\"endereco\":\"Rua A\"}");
            assertThat(tutor.statusCode()).isEqualTo(201);
            var tutorPath = tutor.headers().firstValue("Location").orElseThrow();
            var tutorId = tutorPath.substring(tutorPath.lastIndexOf('/') + 1);
            var dadosPet = "{\"nome\":\"Ló\",\"especie\":\"Cão\",\"peso\":2.5,\"tutorId\":\"" + tutorId + "\"}";
            var pet = requisicao(client, "POST", "/api/v1/pets", dadosPet);
            assertThat(pet.statusCode()).isEqualTo(201);
            var petPath = pet.headers().firstValue("Location").orElseThrow();
            assertThat(requisicao(client, "POST", "/api/v1/pets", dadosPet).statusCode()).isEqualTo(201);
            var pagina = requisicao(client, "GET", "/api/v1/pets?tutorId=" + tutorId + "&tamanho=1", null);
            assertThat(pagina.statusCode()).isEqualTo(200);
            assertThat(pagina.body()).contains("\"totalElementos\":2", "\"totalPaginas\":2");
            assertThat(requisicao(client, "GET", "/api/v1/pets", null).statusCode()).isEqualTo(200);
            assertThat(requisicao(client, "PATCH", tutorPath + "/desativar", null).statusCode()).isEqualTo(204);
            assertThat(requisicao(client, "GET", tutorPath, null).body()).contains("\"ativo\":false");
            assertThat(requisicao(client, "GET", petPath, null).body()).contains(tutorId, "\"ativo\":true");
            assertThat(requisicao(client, "PUT", petPath, dadosPet).statusCode()).isEqualTo(200);
            assertThat(requisicao(client, "POST", "/api/v1/pets", dadosPet).statusCode()).isEqualTo(409);
            assertThat(requisicao(client, "PATCH", petPath + "/desativar", null).statusCode()).isEqualTo(204);
            var historico = requisicao(client, "GET", petPath, null);
            assertThat(historico.statusCode()).isEqualTo(200);
            assertThat(historico.body()).contains("\"ativo\":false", tutorId);
            var ativos = requisicao(client, "GET", "/api/v1/pets?ativo=true&tutorId=" + tutorId, null);
            assertThat(ativos.body()).contains("\"totalElementos\":1");
        }
    }

    private HttpResponse<String> requisicao(HttpClient client, String metodo, String caminho, String json) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token)
                .method(metodo, json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void publicaSaudeEContratoOpenApi() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var saude = client.send(HttpRequest.newBuilder(URI.create(
                    "http://localhost:" + porta + "/actuator/health")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(saude.statusCode()).isEqualTo(200);
            assertThat(saude.body()).contains("\"status\":\"UP\"");

            var contrato = client.send(HttpRequest.newBuilder(URI.create(
                    "http://localhost:" + porta + "/v3/api-docs")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(contrato.statusCode()).isEqualTo(200);
            assertThat(contrato.body()).contains("API Petshop", "openapi");
        }
    }
}

package br.com.petshop.agendamento.configuracao;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class AgendaPropertiesTest {
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(Config.class);

    @Test
    void aceitaCapacidadeConfiguravel() {
        context.withPropertyValues("petshop.agenda.capacidade-simultanea=5").run(result -> {
            assertThat(result).hasNotFailed();
            assertThat(result.getBean(AgendaProperties.class).capacidadeSimultanea()).isEqualTo(5);
        });
    }

    @Test
    void rejeitaCapacidadeZero() {
        context.withPropertyValues("petshop.agenda.capacidade-simultanea=0")
                .run(result -> assertThat(result).hasFailed());
    }

    @Test
    void rejeitaCapacidadeNegativa() {
        context.withPropertyValues("petshop.agenda.capacidade-simultanea=-1")
                .run(result -> assertThat(result).hasFailed());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(AgendaProperties.class)
    static class Config { }
}

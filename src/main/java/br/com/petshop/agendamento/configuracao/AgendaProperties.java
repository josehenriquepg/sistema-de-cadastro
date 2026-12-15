package br.com.petshop.agendamento.configuracao;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("petshop.agenda")
public record AgendaProperties(@Min(1) int capacidadeSimultanea) {
}

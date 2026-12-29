package br.com.petshop.dashboard;

import java.math.BigDecimal;
import java.time.*;
import org.junit.jupiter.api.Test;
import br.com.petshop.dashboard.repository.DashboardRepository;
import br.com.petshop.dashboard.service.DashboardService;
import br.com.petshop.agendamento.configuracao.AgendaProperties;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

class DashboardServiceTest {
    @Test void usaDiaDeSaoPauloMesmoQuandoUtcJaMudou() {
        var repo = mock(DashboardRepository.class);
        var agora = Instant.parse("2026-12-15T01:00:00Z");
        when(repo.resumir(Instant.parse("2026-12-14T03:00:00Z"), Instant.parse("2026-12-15T03:00:00Z"), agora))
                .thenReturn(new DashboardRepository.Totais(3, 4, 2, 1, 1, 2, new BigDecimal("65.00")));
        var resultado = new DashboardService(repo, Clock.fixed(agora, ZoneOffset.UTC), new AgendaProperties(5)).resumo();
        assertThat(resultado.data()).isEqualTo(LocalDate.of(2026, 12, 14));
        assertThat(resultado.ocupacaoAtual()).isEqualTo(2);
        assertThat(resultado.capacidadeSimultanea()).isEqualTo(5);
        assertThat(resultado.faturamentoDia()).isEqualByComparingTo("65.00");
    }
}

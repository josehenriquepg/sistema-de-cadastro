package br.com.petshop.dashboard.service;

import java.time.*;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.petshop.dashboard.dto.ResumoResposta;
import br.com.petshop.dashboard.repository.DashboardRepository;
import br.com.petshop.agendamento.configuracao.AgendaProperties;
import br.com.petshop.agendamento.model.SituacaoAgendamento;

@Service
@Transactional(readOnly = true)
public class DashboardService {
    private final DashboardRepository repository;
    private final Clock relogio;
    private final AgendaProperties agenda;
    public DashboardService(DashboardRepository repository, Clock relogio, AgendaProperties agenda) {
        this.repository = repository; this.relogio = relogio; this.agenda = agenda;
    }
    public ResumoResposta resumo() {
        var zona = ZoneId.of("America/Sao_Paulo");
        var agora = relogio.instant();
        var dia = agora.atZone(zona).toLocalDate();
        var total = repository.resumir(dia.atStartOfDay(zona).toInstant(),
                dia.plusDays(1).atStartOfDay(zona).toInstant(), agora);
        return new ResumoResposta(dia, zona.getId(), agora, total.tutores(), total.pets(),
                Map.of(SituacaoAgendamento.AGENDADO, total.agendados(),
                       SituacaoAgendamento.CONCLUIDO, total.concluidos(),
                       SituacaoAgendamento.CANCELADO, total.cancelados()),
                total.ocupacao(), agenda.capacidadeSimultanea(), total.faturamento());
    }
}

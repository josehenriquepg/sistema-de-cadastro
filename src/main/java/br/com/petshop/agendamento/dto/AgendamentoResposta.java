package br.com.petshop.agendamento.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import br.com.petshop.agendamento.model.*;

public record AgendamentoResposta(UUID id, UUID petId, UUID servicoId, Instant dataHora, Instant fim,
        int duracaoMinutos, BigDecimal valorCobrado, SituacaoAgendamento situacao,
        String petNome, String tutorNome, String servicoNome) {
    public static AgendamentoResposta de(Agendamento a) {
        return new AgendamentoResposta(a.getId(), a.getPet().getId(), a.getServico().getId(),
                a.getInicio(), a.getFim(), a.getDuracaoMinutos(), a.getValorCobrado(), a.getSituacao(),
                a.getPet().getNome(), a.getPet().getTutor().getNome(), a.getServico().getNome());
    }
}

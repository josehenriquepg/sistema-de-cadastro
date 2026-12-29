package br.com.petshop.dashboard.repository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DashboardRepository {
    private final NamedParameterJdbcTemplate jdbc;
    public DashboardRepository(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }
    public record Totais(long tutores, long pets, long agendados, long concluidos, long cancelados,
            long ocupacao, BigDecimal faturamento) { }
    public Totais resumir(Instant inicio, Instant fim, Instant agora) {
        return jdbc.queryForObject("""
                select
                  (select count(*) from petshop.tutores where ativo) as tutores,
                  (select count(*) from petshop.pets where ativo) as pets,
                  count(*) filter (where situacao = 'AGENDADO') as agendados,
                  count(*) filter (where situacao = 'CONCLUIDO') as concluidos,
                  count(*) filter (where situacao = 'CANCELADO') as cancelados,
                  (select count(*) from petshop.agendamentos
                   where situacao <> 'CANCELADO' and inicio <= :agora and fim > :agora) as ocupacao,
                  coalesce(sum(valor_cobrado) filter (where situacao = 'CONCLUIDO'), 0) as faturamento
                from petshop.agendamentos where inicio >= :inicio and inicio < :fim
                """, Map.of("inicio", Timestamp.from(inicio), "fim", Timestamp.from(fim),
                        "agora", Timestamp.from(agora)),
                (rs, row) -> new Totais(rs.getLong("tutores"), rs.getLong("pets"),
                        rs.getLong("agendados"), rs.getLong("concluidos"), rs.getLong("cancelados"),
                        rs.getLong("ocupacao"), rs.getBigDecimal("faturamento")));
    }
}

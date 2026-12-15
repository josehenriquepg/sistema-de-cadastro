package br.com.petshop.agendamento.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import jakarta.persistence.*;
import br.com.petshop.pet.model.Pet;
import br.com.petshop.servico.model.Servico;

@Entity
@Table(name = "agendamentos", schema = "petshop")
public class Agendamento {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pet_id", nullable = false)
    private Pet pet;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "servico_id", nullable = false)
    private Servico servico;
    @Column(nullable = false, columnDefinition = "timestamp with time zone")
    private Instant inicio;
    @Column(nullable = false, columnDefinition = "timestamp with time zone")
    private Instant fim;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal valorCobrado;
    @Column(nullable = false)
    private int duracaoMinutos;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SituacaoAgendamento situacao = SituacaoAgendamento.AGENDADO;
    @Version
    private long versao;

    protected Agendamento() { }
    public Agendamento(Pet pet, Servico servico, Instant inicio, BigDecimal valor) {
        this.pet = pet;
        this.servico = servico;
        this.valorCobrado = valor;
        this.duracaoMinutos = servico.getDuracaoMinutos();
        reagendar(inicio);
    }
    public void reagendar(Instant inicio) {
        this.inicio = inicio;
        this.fim = inicio.plus(duracaoMinutos, ChronoUnit.MINUTES);
    }
    public void cancelar() { situacao = SituacaoAgendamento.CANCELADO; }
    public void concluir() { situacao = SituacaoAgendamento.CONCLUIDO; }
    public UUID getId() { return id; }
    public Pet getPet() { return pet; }
    public Servico getServico() { return servico; }
    public Instant getInicio() { return inicio; }
    public Instant getFim() { return fim; }
    public BigDecimal getValorCobrado() { return valorCobrado; }
    public int getDuracaoMinutos() { return duracaoMinutos; }
    public SituacaoAgendamento getSituacao() { return situacao; }
}

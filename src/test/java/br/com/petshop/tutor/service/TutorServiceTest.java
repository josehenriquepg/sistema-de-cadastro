package br.com.petshop.tutor.service;

import java.util.*;
import org.junit.jupiter.api.Test;
import br.com.petshop.tutor.dto.TutorRequisicao;
import br.com.petshop.tutor.model.Tutor;
import br.com.petshop.tutor.repository.TutorRepository;
import br.com.petshop.compartilhado.erro.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class TutorServiceTest {
    private final TutorRepository repository = mock(TutorRepository.class);
    private final TutorService service = new TutorService(repository);
    private final UUID id = UUID.randomUUID();
    private final Tutor tutor = new Tutor(new TutorRequisicao("É", "123", "a@exemplo.com", "Rua A"));
    @Test void desativaSemExcluirERepeticaoEIdempotente() {
        when(repository.buscarParaAlteracao(id)).thenReturn(Optional.of(tutor));
        service.desativar(id);
        service.desativar(id);
        assertThat(tutor.isAtivo()).isFalse();
        verify(repository, never()).delete(any());
        verify(repository, never()).deleteById(any());
    }
    @Test void impedeNovoVinculoATutorInativo() {
        tutor.desativar();
        when(repository.buscarParaAlteracao(id)).thenReturn(Optional.of(tutor));
        assertThatThrownBy(() -> service.buscarAtivoParaVinculo(id)).isInstanceOf(ConflitoException.class);
    }
    @Test void informaTutorInexistente() {
        when(repository.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.buscar(id)).isInstanceOf(RecursoNaoEncontradoException.class);
    }
    @Test void permiteConsultarInativo() {
        tutor.desativar();
        when(repository.findById(id)).thenReturn(Optional.of(tutor));
        assertThat(service.buscar(id).ativo()).isFalse();
    }
}

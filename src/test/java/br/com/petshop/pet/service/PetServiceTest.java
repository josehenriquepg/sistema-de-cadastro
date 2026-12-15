package br.com.petshop.pet.service;

import java.util.*;
import org.junit.jupiter.api.Test;
import br.com.petshop.pet.dto.PetRequisicao;
import br.com.petshop.pet.model.Pet;
import br.com.petshop.pet.repository.PetRepository;
import br.com.petshop.tutor.model.Tutor;
import br.com.petshop.tutor.service.TutorService;
import br.com.petshop.compartilhado.erro.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class PetServiceTest {
    private final PetRepository repository = mock(PetRepository.class);
    private final TutorService tutores = mock(TutorService.class);
    private final PetService service = new PetService(repository, tutores);
    private final UUID id = UUID.randomUUID();
    private final UUID tutorId = UUID.randomUUID();
    @Test void naoGravaQuandoTutorNaoPodeReceberPet() {
        when(tutores.buscarAtivoParaVinculo(tutorId)).thenThrow(new ConflitoException("Tutor inativo"));
        assertThatThrownBy(() -> service.criar(dados(tutorId))).isInstanceOf(ConflitoException.class);
        verify(repository, never()).save(any());
    }
    @Test void desativaPreservandoTutorENaoExclui() {
        var tutor = mock(Tutor.class);
        var pet = new Pet(dados(tutorId), tutor);
        when(repository.buscarParaAlteracao(id)).thenReturn(Optional.of(pet));
        service.desativar(id);
        assertThat(pet.isAtivo()).isFalse();
        assertThat(pet.getTutor()).isSameAs(tutor);
        verify(repository, never()).delete(any());
        verify(repository, never()).deleteById(any());
    }
    @Test void permiteCorrigirPetDoMesmoTutorInativo() {
        var tutor = mock(Tutor.class);
        when(tutor.getId()).thenReturn(tutorId);
        when(repository.buscarParaAlteracao(id)).thenReturn(Optional.of(new Pet(dados(tutorId), tutor)));
        assertThat(service.atualizar(id, dados(tutorId)).tutorId()).isEqualTo(tutorId);
        verifyNoInteractions(tutores);
    }
    @Test void transferenciaExigeNovoTutorAtivo() {
        var tutor = mock(Tutor.class);
        when(tutor.getId()).thenReturn(tutorId);
        var pet = new Pet(dados(tutorId), tutor);
        var novoId = UUID.randomUUID();
        when(repository.buscarParaAlteracao(id)).thenReturn(Optional.of(pet));
        when(tutores.buscarAtivoParaVinculo(novoId)).thenThrow(new ConflitoException("Tutor inativo"));
        assertThatThrownBy(() -> service.atualizar(id, dados(novoId))).isInstanceOf(ConflitoException.class);
        assertThat(pet.getTutor()).isSameAs(tutor);
    }
    private PetRequisicao dados(UUID tutor) {
        return new PetRequisicao("Ló", "Cão", null, null, null, "Alergia", tutor);
    }
}

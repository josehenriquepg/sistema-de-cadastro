package br.com.petshop.pet.service;

import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.petshop.compartilhado.dto.PaginaResposta;
import br.com.petshop.compartilhado.erro.RecursoNaoEncontradoException;
import br.com.petshop.pet.dto.*;
import br.com.petshop.pet.model.Pet;
import br.com.petshop.pet.repository.PetRepository;
import br.com.petshop.tutor.service.TutorService;

@Service
@Transactional(readOnly = true)
public class PetService {
    private final PetRepository repository;
    private final TutorService tutores;
    public PetService(PetRepository repository, TutorService tutores) {
        this.repository = repository;
        this.tutores = tutores;
    }
    @Transactional
    public PetResposta criar(PetRequisicao dados) {
        var tutor = tutores.buscarAtivoParaVinculo(dados.tutorId());
        return PetResposta.de(repository.save(new Pet(dados, tutor)));
    }
    public PetResposta buscar(UUID id) { return PetResposta.de(encontrar(id)); }
    public PaginaResposta<PetResposta> listar(Boolean ativo, UUID tutorId, int pagina, int tamanho) {
        return PaginaResposta.de(repository.listar(ativo, tutorId,
                PageRequest.of(pagina, tamanho, Sort.by("id"))).map(PetResposta::de));
    }
    @Transactional
    public PetResposta atualizar(UUID id, PetRequisicao dados) {
        var pet = encontrarParaAlteracao(id);
        // Permite corrigir dados históricos mantendo o tutor inativo já vinculado.
        var tutor = pet.getTutor().getId().equals(dados.tutorId())
                ? pet.getTutor() : tutores.buscarAtivoParaVinculo(dados.tutorId());
        pet.atualizar(dados, tutor);
        return PetResposta.de(pet);
    }
    @Transactional
    public void desativar(UUID id) { encontrarParaAlteracao(id).desativar(); }
    private Pet encontrarParaAlteracao(UUID id) {
        return repository.buscarParaAlteracao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pet não encontrado."));
    }
    private Pet encontrar(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pet não encontrado."));
    }
}

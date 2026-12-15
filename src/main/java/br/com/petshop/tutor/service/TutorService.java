package br.com.petshop.tutor.service;

import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.petshop.compartilhado.dto.PaginaResposta;
import br.com.petshop.compartilhado.erro.*;
import br.com.petshop.tutor.dto.*;
import br.com.petshop.tutor.model.Tutor;
import br.com.petshop.tutor.repository.TutorRepository;

@Service
@Transactional(readOnly = true)
public class TutorService {
    private final TutorRepository repository;
    public TutorService(TutorRepository repository) { this.repository = repository; }

    @Transactional
    public TutorResposta criar(TutorRequisicao dados) {
        return TutorResposta.de(repository.save(new Tutor(dados)));
    }
    public TutorResposta buscar(UUID id) {
        return TutorResposta.de(repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tutor não encontrado.")));
    }
    public PaginaResposta<TutorResposta> listar(Boolean ativo, int pagina, int tamanho) {
        var pageable = PageRequest.of(pagina, tamanho, Sort.by("id"));
        var resultado = ativo == null ? repository.findAll(pageable) : repository.findByAtivo(ativo, pageable);
        return PaginaResposta.de(resultado.map(TutorResposta::de));
    }
    @Transactional
    public TutorResposta atualizar(UUID id, TutorRequisicao dados) {
        var tutor = buscarParaAlteracao(id);
        tutor.atualizar(dados);
        return TutorResposta.de(tutor);
    }
    @Transactional
    public void desativar(UUID id) { buscarParaAlteracao(id).desativar(); }

    // O bloqueio serializa vínculo de pet e desativação de tutor.
    @Transactional
    public Tutor buscarAtivoParaVinculo(UUID id) {
        var tutor = buscarParaAlteracao(id);
        if (!tutor.isAtivo()) { throw new ConflitoException("Não é possível vincular pet a tutor inativo."); }
        return tutor;
    }
    private Tutor buscarParaAlteracao(UUID id) {
        return repository.buscarParaAlteracao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Tutor não encontrado."));
    }
}

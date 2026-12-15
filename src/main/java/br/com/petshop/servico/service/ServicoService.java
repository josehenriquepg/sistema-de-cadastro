package br.com.petshop.servico.service;

import java.util.UUID;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.com.petshop.compartilhado.dto.PaginaResposta;
import br.com.petshop.compartilhado.erro.RecursoNaoEncontradoException;
import br.com.petshop.servico.dto.*;
import br.com.petshop.servico.model.Servico;
import br.com.petshop.servico.repository.ServicoRepository;

@Service
@Transactional(readOnly = true)
public class ServicoService {
    private final ServicoRepository repository;
    public ServicoService(ServicoRepository repository) { this.repository = repository; }
    @Transactional
    public ServicoResposta criar(ServicoRequisicao dados) {
        return ServicoResposta.de(repository.save(new Servico(dados)));
    }
    public ServicoResposta buscar(UUID id) {
        return ServicoResposta.de(repository.findById(id).orElseThrow(this::naoEncontrado));
    }
    public PaginaResposta<ServicoResposta> listar(Boolean ativo, int pagina, int tamanho) {
        var pageable = PageRequest.of(pagina, tamanho, Sort.by("id"));
        var resultado = ativo == null ? repository.findAll(pageable) : repository.findByAtivo(ativo, pageable);
        return PaginaResposta.de(resultado.map(ServicoResposta::de));
    }
    @Transactional
    public ServicoResposta atualizar(UUID id, ServicoRequisicao dados) {
        var servico = repository.buscarParaAlteracao(id).orElseThrow(this::naoEncontrado);
        servico.atualizar(dados);
        return ServicoResposta.de(servico);
    }
    @Transactional
    public void desativar(UUID id) {
        repository.buscarParaAlteracao(id).orElseThrow(this::naoEncontrado).desativar();
    }
    private RecursoNaoEncontradoException naoEncontrado() {
        return new RecursoNaoEncontradoException("Serviço não encontrado.");
    }
}

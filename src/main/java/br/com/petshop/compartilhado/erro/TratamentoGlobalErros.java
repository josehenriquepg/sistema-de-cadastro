package br.com.petshop.compartilhado.erro;

import java.util.LinkedHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class TratamentoGlobalErros extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(TratamentoGlobalErros.class);

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ProblemDetail> autenticacao(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(problema(HttpStatus.UNAUTHORIZED, "Credenciais inválidas ou acesso revogado."));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail acessoNegado(AccessDeniedException ex) {
        return problema(HttpStatus.FORBIDDEN, "Seu perfil não permite esta operação.");
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ProblemDetail naoEncontrado(RecursoNaoEncontradoException ex) {
        return problema(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ConflitoException.class)
    ProblemDetail conflito(ConflitoException ex) {
        return problema(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler({DataIntegrityViolationException.class, OptimisticLockingFailureException.class,
            PessimisticLockingFailureException.class})
    ProblemDetail conflitoPersistencia(Exception ex) {
        return problema(HttpStatus.CONFLICT, "Dados em conflito. Consulte o registro e tente novamente.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var erro = problema(HttpStatus.BAD_REQUEST, "Revise os campos informados.");
        var campos = new LinkedHashMap<String, String>();
        ex.getBindingResult().getFieldErrors().forEach(e -> campos.putIfAbsent(e.getField(), e.getDefaultMessage()));
        erro.setProperty("campos", campos);
        return new ResponseEntity<>(erro, headers, status);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return super.handleExceptionInternal(ex,
                problema(status, "Requisição inválida ou não suportada. Confira os parâmetros e o corpo enviado."),
                headers, status, request);
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception ex) {
        LOG.error("Falha inesperada ao processar requisição", ex);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Não foi possível processar a requisição.");
    }

    private static ProblemDetail problema(HttpStatusCode status, String detalhe) {
        var erro = ProblemDetail.forStatusAndDetail(status, detalhe);
        erro.setTitle(switch (status.value()) {
            case 400 -> "Dados inválidos";
            case 401 -> "Não autenticado";
            case 403 -> "Acesso negado";
            case 404 -> "Recurso não encontrado";
            case 409 -> "Conflito";
            case 500 -> "Erro interno";
            default -> "Erro na requisição";
        });
        return erro;
    }
}

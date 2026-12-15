package br.com.petshop.seguranca.configuracao;

import java.io.IOException;
import jakarta.servlet.http.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

@Component
public class ErrosSeguranca implements AuthenticationEntryPoint, AccessDeniedHandler {
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex) throws IOException {
        response.setHeader("WWW-Authenticate", "Bearer");
        escrever(response, 401, "Não autenticado", "Informe um token válido.");
    }
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex) throws IOException {
        escrever(response, 403, "Acesso negado", "Seu perfil não permite esta operação.");
    }
    private void escrever(HttpServletResponse response, int status, String titulo, String detalhe) throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write("""
                {"type":"about:blank","status":%d,"title":"%s","detail":"%s"}
                """.formatted(status, titulo, detalhe));
    }
}

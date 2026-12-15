package br.com.petshop.seguranca.configuracao;

import jakarta.validation.Validator;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import br.com.petshop.usuario.service.UsuarioService;

@Configuration
public class AdministradorInicial {
    @Bean
    ApplicationRunner criarAdministrador(UsuarioService usuarios, Environment ambiente, Validator validator) {
        return args -> usuarios.inicializarAdministrador(ambiente, validator);
    }
}

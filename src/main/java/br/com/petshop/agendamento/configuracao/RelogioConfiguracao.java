package br.com.petshop.agendamento.configuracao;

import java.time.Clock;
import org.springframework.context.annotation.*;

@Configuration
public class RelogioConfiguracao {
    @Bean
    Clock relogio() { return Clock.systemUTC(); }
}

package br.com.petshop.seguranca.configuracao;

import java.util.Map;
import java.util.List;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;
import br.com.petshop.seguranca.service.ConversorAutenticacaoJwt;

@Configuration
public class SegurancaConfiguracao {
    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of("http://localhost:5173", "http://localhost:3000"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setExposedHeaders(List.of("Location"));
        cors.setAllowCredentials(false);
        cors.setMaxAge(3600L);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }
    @Bean
    PasswordEncoder passwordEncoder() {
        String algoritmo = "pbkdf2@SpringSecurity_v5_8";
        return new DelegatingPasswordEncoder(algoritmo,
                Map.of(algoritmo, Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8()));
    }
    @Bean
    SecurityFilterChain api(HttpSecurity http, ConversorAutenticacaoJwt conversor, ErrosSeguranca erros) throws Exception {
        return http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // Autenticação exclusivamente por Authorization: Bearer, sem cookies de sessão.
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/autenticacao/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/swagger-ui.html",
                                "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/api/v1/usuarios", "/api/v1/usuarios/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/servicos", "/api/v1/servicos/**")
                                .hasAnyRole("ADMIN", "ATENDENTE")
                        .requestMatchers("/api/v1/servicos", "/api/v1/servicos/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/tutores", "/api/v1/tutores/**", "/api/v1/pets", "/api/v1/pets/**",
                                "/api/v1/dashboard/resumo",
                                "/api/v1/agendamentos", "/api/v1/agendamentos/**",
                                "/api/v1/autenticacao/me", "/api/v1/autenticacao/senha", "/api/v1/autenticacao/sair")
                                .hasAnyRole("ADMIN", "ATENDENTE")
                        .anyRequest().denyAll())
                .exceptionHandling(e -> e.authenticationEntryPoint(erros).accessDeniedHandler(erros))
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(conversor))
                        .authenticationEntryPoint(erros).accessDeniedHandler(erros))
                .build();
    }
}

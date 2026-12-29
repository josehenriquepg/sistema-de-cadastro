package br.com.petshop.dashboard.controller;

import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import br.com.petshop.dashboard.dto.ResumoResposta;
import br.com.petshop.dashboard.service.DashboardService;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "dashboard")
public class DashboardController {
    private final DashboardService service;
    public DashboardController(DashboardService service) { this.service = service; }
    @GetMapping("/resumo")
    @Operation(summary = "Resumo do dia em São Paulo; faturamento de concluídos com início no dia e ocupação no instante atual")
    public ResumoResposta resumo() { return service.resumo(); }
}

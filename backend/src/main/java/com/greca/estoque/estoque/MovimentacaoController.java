package com.greca.estoque.estoque;

import com.greca.estoque.shared.RegraNegocioException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Registro geral de entradas e saídas (todos os produtos). */
@RestController
@RequestMapping("/api/movimentacoes")
public class MovimentacaoController {

    private final EstoqueService service;

    public MovimentacaoController(EstoqueService service) {
        this.service = service;
    }

    /** GET /api/movimentacoes?tipo=todos|entrada|saida|ajuste&busca=&de=2026-12-01&ate=2026-12-31 */
    @GetMapping
    public List<MovimentacaoResponse> listar(
            @RequestParam(defaultValue = "todos") String tipo,
            @RequestParam(defaultValue = "") String busca,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        return service.registros(lerTipo(tipo), busca, de, ate);
    }

    /** CCs, nomes e destinos já usados, para sugerir no formulário de saída. */
    @GetMapping("/sugestoes")
    public EstoqueService.Sugestoes sugestoes() {
        return service.sugestoes();
    }

    private static TipoMovimentacao lerTipo(String tipo) {
        if (tipo.isBlank() || tipo.equalsIgnoreCase("todos")) {
            return null;
        }
        try {
            return TipoMovimentacao.valueOf(tipo.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new RegraNegocioException("tipo", "Tipo inválido: " + tipo);
        }
    }
}

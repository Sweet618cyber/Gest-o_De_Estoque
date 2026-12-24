package com.greca.estoque.estoque;

import com.greca.estoque.acesso.UsuarioLogado;
import com.greca.estoque.shared.RegraNegocioException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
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

    /**
     * Mesmos filtros da tela, em planilha do Excel (.xlsx).
     * GET /api/movimentacoes/exportar?tipo=todos&busca=&de=2026-12-01&ate=2026-12-31
     */
    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar(
            @RequestAttribute(UsuarioLogado.ATRIBUTO) UsuarioLogado eu,
            @RequestParam(defaultValue = "todos") String tipo,
            @RequestParam(defaultValue = "") String busca,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        TipoMovimentacao filtro = lerTipo(tipo);
        List<MovimentacaoResponse> registros = service.paraExportar(filtro, busca, de, ate);
        String nomeDoTipo = filtro == null ? "Entradas e saídas" : "Só " + PlanilhaMovimentacoes.nomeDoTipo(filtro).toLowerCase(Locale.ROOT) + "s";
        byte[] planilha = PlanilhaMovimentacoes.gerar(registros,
                new PlanilhaMovimentacoes.Filtros(nomeDoTipo, busca, de, ate, eu.nome()));

        String arquivo = "entradas-e-saidas"
                + (de != null ? "_" + de : "") + (ate != null ? "_a_" + ate : "") + ".xlsx";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(arquivo).build().toString())
                .body(planilha);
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

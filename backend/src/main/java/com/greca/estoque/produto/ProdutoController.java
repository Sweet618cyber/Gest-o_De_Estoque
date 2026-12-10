package com.greca.estoque.produto;

import com.greca.estoque.shared.FiltroStatus;
import com.greca.estoque.shared.StatusRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de produtos. Não existe DELETE: produto é só inativado (PATCH /status),
 * para preservar o histórico de movimentações.
 */
@RestController
@RequestMapping("/api/produtos")
public class ProdutoController {

    private final ProdutoService service;

    public ProdutoController(ProdutoService service) {
        this.service = service;
    }

    /** GET /api/produtos?busca=texto&status=ativos|inativos|todos */
    @GetMapping
    public List<ProdutoResponse> listar(@RequestParam(defaultValue = "") String busca,
                                        @RequestParam(defaultValue = "ativos") String status) {
        return service.listar(busca, FiltroStatus.de(status)).stream().map(ProdutoResponse::de).toList();
    }

    /** Categorias já usadas, para sugerir no formulário. */
    @GetMapping("/categorias")
    public List<String> categorias() {
        return service.categorias();
    }

    /** Unidades de medida aceitas. */
    @GetMapping("/unidades")
    public List<UnidadeResponse> unidades() {
        return Arrays.stream(Unidade.values()).map(u -> new UnidadeResponse(u.name(), u.getDescricao())).toList();
    }

    @GetMapping("/{id}")
    public ProdutoResponse buscar(@PathVariable Long id) {
        return ProdutoResponse.de(service.buscar(id));
    }

    @PostMapping
    public ResponseEntity<ProdutoResponse> criar(@Valid @RequestBody ProdutoRequest req) {
        Produto criado = service.criar(req);
        return ResponseEntity.created(URI.create("/api/produtos/" + criado.getId()))
                .body(ProdutoResponse.de(criado));
    }

    @PutMapping("/{id}")
    public ProdutoResponse atualizar(@PathVariable Long id, @Valid @RequestBody ProdutoRequest req) {
        return ProdutoResponse.de(service.atualizar(id, req));
    }

    @PatchMapping("/{id}/status")
    public ProdutoResponse alterarStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req) {
        return ProdutoResponse.de(service.alterarStatus(id, req.ativo()));
    }

    public record UnidadeResponse(String codigo, String descricao) {
    }
}

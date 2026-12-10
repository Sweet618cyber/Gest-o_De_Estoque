package com.greca.estoque.fornecedor;

import com.greca.estoque.shared.FiltroStatus;
import com.greca.estoque.shared.StatusRequest;
import jakarta.validation.Valid;
import java.net.URI;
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
 * API de fornecedores. Não existe DELETE: fornecedor é só inativado (PATCH /status),
 * para preservar o histórico de compras.
 */
@RestController
@RequestMapping("/api/fornecedores")
public class FornecedorController {

    private final FornecedorService service;

    public FornecedorController(FornecedorService service) {
        this.service = service;
    }

    /** GET /api/fornecedores?busca=texto&status=ativos|inativos|todos */
    @GetMapping
    public List<FornecedorResponse> listar(@RequestParam(defaultValue = "") String busca,
                                           @RequestParam(defaultValue = "ativos") String status) {
        return service.listar(busca, FiltroStatus.de(status)).stream().map(FornecedorResponse::de).toList();
    }

    @GetMapping("/{id}")
    public FornecedorResponse buscar(@PathVariable Long id) {
        return FornecedorResponse.de(service.buscar(id));
    }

    @PostMapping
    public ResponseEntity<FornecedorResponse> criar(@Valid @RequestBody FornecedorRequest req) {
        Fornecedor criado = service.criar(req);
        return ResponseEntity.created(URI.create("/api/fornecedores/" + criado.getId()))
                .body(FornecedorResponse.de(criado));
    }

    @PutMapping("/{id}")
    public FornecedorResponse atualizar(@PathVariable Long id, @Valid @RequestBody FornecedorRequest req) {
        return FornecedorResponse.de(service.atualizar(id, req));
    }

    @PatchMapping("/{id}/status")
    public FornecedorResponse alterarStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req) {
        return FornecedorResponse.de(service.alterarStatus(id, req.ativo()));
    }
}

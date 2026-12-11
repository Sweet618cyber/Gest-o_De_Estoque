package com.greca.estoque.estoque;

import com.greca.estoque.acesso.UsuarioLogado;
import com.greca.estoque.produto.ProdutoResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de estoque. Cada operação devolve o produto já com o saldo e o custo médio novos.
 * A lista de saldos usa GET /api/produtos.
 */
@RestController
@RequestMapping("/api/estoque/{produtoId}")
public class EstoqueController {

    private final EstoqueService service;

    public EstoqueController(EstoqueService service) {
        this.service = service;
    }

    @PostMapping("/entrada")
    public ProdutoResponse entrada(@RequestAttribute(UsuarioLogado.ATRIBUTO) UsuarioLogado eu, @PathVariable Long produtoId,
                                    @Valid @RequestBody MovimentacaoRequests.Entrada req) {
        return ProdutoResponse.de(service.entrada(produtoId, req, eu.nome()));
    }

    @PostMapping("/saida")
    public ProdutoResponse saida(@RequestAttribute(UsuarioLogado.ATRIBUTO) UsuarioLogado eu, @PathVariable Long produtoId,
                                    @Valid @RequestBody MovimentacaoRequests.Saida req) {
        return ProdutoResponse.de(service.saida(produtoId, req, eu.nome()));
    }

    @PostMapping("/ajuste")
    public ProdutoResponse ajuste(@RequestAttribute(UsuarioLogado.ATRIBUTO) UsuarioLogado eu, @PathVariable Long produtoId,
                                    @Valid @RequestBody MovimentacaoRequests.Ajuste req) {
        return ProdutoResponse.de(service.ajuste(produtoId, req, eu.nome()));
    }

    @GetMapping("/movimentacoes")
    public List<MovimentacaoResponse> historico(@PathVariable Long produtoId) {
        return service.historico(produtoId);
    }
}

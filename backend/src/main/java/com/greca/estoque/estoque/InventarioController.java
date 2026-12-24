package com.greca.estoque.estoque;

import com.greca.estoque.acesso.UsuarioLogado;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Inventário em lote. Só administradores (ver ControleDeAcesso). */
@RestController
@RequestMapping("/api/inventario")
public class InventarioController {

    private final EstoqueService service;

    public InventarioController(EstoqueService service) {
        this.service = service;
    }

    @PostMapping
    public Inventario.Resultado registrar(@RequestAttribute(UsuarioLogado.ATRIBUTO) UsuarioLogado eu,
                                          @Valid @RequestBody Inventario.Request req) {
        return service.inventario(req, eu.nome());
    }
}

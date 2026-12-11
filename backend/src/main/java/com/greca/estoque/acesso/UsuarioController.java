package com.greca.estoque.acesso;

import com.greca.estoque.shared.StatusRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Cadastro de usuários. Só administradores (ver {@link ControleDeAcesso}). */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping
    public List<AcessoDtos.UsuarioResponse> listar() {
        return service.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AcessoDtos.UsuarioResponse criar(@Valid @RequestBody AcessoDtos.NovoUsuario req) {
        return service.criar(req);
    }

    @PutMapping("/{id}")
    public AcessoDtos.UsuarioResponse atualizar(@RequestAttribute(UsuarioLogado.ATRIBUTO) UsuarioLogado eu,
                                                @PathVariable Long id, @Valid @RequestBody AcessoDtos.EditarUsuario req) {
        return service.atualizar(eu, id, req);
    }

    @PatchMapping("/{id}/status")
    public AcessoDtos.UsuarioResponse alterarStatus(@RequestAttribute(UsuarioLogado.ATRIBUTO) UsuarioLogado eu,
                                                    @PathVariable Long id, @Valid @RequestBody StatusRequest req) {
        return service.alterarStatus(eu, id, req.ativo());
    }

    @PostMapping("/{id}/senha")
    public AcessoDtos.UsuarioResponse redefinirSenha(@PathVariable Long id,
                                                     @Valid @RequestBody AcessoDtos.RedefinirSenha req) {
        return service.redefinirSenha(id, req);
    }
}

package com.greca.estoque.acesso;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Login e a conta de quem está logado. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AutenticacaoService service;

    public AuthController(AutenticacaoService service) {
        this.service = service;
    }

    /** Único endpoint da API que não exige login. */
    @PostMapping("/login")
    public AcessoDtos.LoginResponse login(@Valid @RequestBody AcessoDtos.Login req) {
        return service.login(req);
    }

    /** Sair: o JWT atual (e os de outros navegadores deste usuário) deixa de valer. */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestAttribute(UsuarioLogado.ATRIBUTO) UsuarioLogado eu) {
        service.logout(eu);
    }

    @GetMapping("/eu")
    public AcessoDtos.UsuarioResponse eu(@RequestAttribute(UsuarioLogado.ATRIBUTO) UsuarioLogado eu) {
        return service.eu(eu);
    }

    @PostMapping("/senha")
    /** Devolve um JWT novo: o antigo deixa de valer com a troca. */
    public AcessoDtos.LoginResponse trocarSenha(@RequestAttribute(UsuarioLogado.ATRIBUTO) UsuarioLogado eu,
                                                  @Valid @RequestBody AcessoDtos.TrocarSenha req) {
        return service.trocarSenha(eu, req);
    }
}

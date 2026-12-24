package com.greca.estoque;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.greca.estoque.acesso.Perfil;
import com.greca.estoque.acesso.UsuariosDeTeste;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** Login, senha provisória, perfis e usuários. Cada teste desfaz o que gravou. */
@SpringBootTest
@Transactional
class ApiAcessoTest {

    @Autowired
    private WebApplicationContext contexto;

    private MockMvc mvc;
    private String admin;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
        admin = UsuariosDeTeste.token(contexto, "Ana Souza", "ana", Perfil.ADMIN);
    }

    private ResultActions como(String token, MockHttpServletRequestBuilder req, String corpo) throws Exception {
        if (token != null) {
            req.header("Authorization", UsuariosDeTeste.bearer(token));
        }
        if (corpo != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(corpo);
        }
        return mvc.perform(req);
    }

    private ResultActions login(String login, String senha) throws Exception {
        return como(null, post("/api/auth/login"), """
                {"login": "%s", "senha": "%s"}""".formatted(login, senha));
    }

    private String token(ResultActions resposta) throws Exception {
        return JsonPath.read(resposta.andReturn().getResponse().getContentAsString(), "$.token");
    }

    /** Admin cadastra o Bruno com senha provisória. Devolve o id. */
    private Integer cadastrarBruno(Perfil perfil) throws Exception {
        String corpo = como(admin, post("/api/usuarios"), """
                {"nome": "Bruno Lima", "login": "Bruno.Lima", "perfil": "%s", "senha": "provisoria1"}""".formatted(perfil))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.login").value("bruno.lima"))
                .andExpect(jsonPath("$.trocarSenha").value(true))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.id");
    }

    @Test
    void semLoginNaoAcessaNada() throws Exception {
        como(null, get("/api/produtos"), null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("Faça login para continuar"));
        como("token-inventado", get("/api/produtos"), null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("Login inválido. Entre de novo"));
    }

    @Test
    void loginDevolveUmJwtAssinadoQueNaoPodeSerAlterado() throws Exception {
        cadastrarBruno(Perfil.COLABORADOR);
        String jwt = token(login("bruno.lima", "provisoria1"));
        String[] partes = jwt.split("\\.");
        org.junit.jupiter.api.Assertions.assertEquals(3, partes.length, "JWT tem cabeçalho.conteúdo.assinatura");
        String conteudo = new String(java.util.Base64.getUrlDecoder().decode(partes[1]));
        org.junit.jupiter.api.Assertions.assertTrue(conteudo.contains("\"perfil\":\"COLABORADOR\""), conteudo);
        org.junit.jupiter.api.Assertions.assertTrue(conteudo.contains("\"exp\""), conteudo);

        // Alguém troca o perfil para ADMIN no conteúdo: a assinatura não bate mais
        String adulterado = conteudo.replace("COLABORADOR", "ADMIN");
        String falso = partes[0] + "." + java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(adulterado.getBytes()) + "." + partes[2];
        como(falso, get("/api/auth/eu"), null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("Login inválido. Entre de novo"));
    }

    @Test
    void primeiroLoginObrigaATrocarASenha() throws Exception {
        cadastrarBruno(Perfil.COLABORADOR);
        String bruno = token(login("BRUNO.LIMA", "provisoria1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.nome").value("Bruno Lima"))
                .andExpect(jsonPath("$.usuario.perfil").value("COLABORADOR"))
                .andExpect(jsonPath("$.usuario.trocarSenha").value(true)));

        como(bruno, get("/api/produtos"), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Troque a sua senha provisória antes de continuar"));

        como(bruno, post("/api/auth/senha"), """
                {"senhaAtual": "errada", "novaSenha": "minha-senha-nova"}""")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.erros.senhaAtual").value("Senha atual incorreta"));
        como(bruno, post("/api/auth/senha"), """
                {"senhaAtual": "provisoria1", "novaSenha": "curta"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.novaSenha").exists());
        String antigo = bruno;
        bruno = token(como(bruno, post("/api/auth/senha"), """
                {"senhaAtual": "provisoria1", "novaSenha": "minha-senha-nova"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.trocarSenha").value(false)));

        // Com a troca, vem um JWT novo; o antigo deixa de valer
        como(bruno, get("/api/produtos"), null).andExpect(status().isOk());
        como(antigo, get("/api/produtos"), null).andExpect(status().isUnauthorized());
        login("bruno.lima", "minha-senha-nova").andExpect(status().isOk());
        login("bruno.lima", "provisoria1").andExpect(status().isUnauthorized());
    }

    @Test
    void cincoSenhasErradasBloqueiamOLogin() throws Exception {
        cadastrarBruno(Perfil.COLABORADOR);
        for (int i = 0; i < 5; i++) {
            login("bruno.lima", "errada")
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensagem").value("Usuário ou senha inválidos"));
        }
        // Mesmo com a senha certa, fica bloqueado
        login("bruno.lima", "provisoria1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.startsWith("Muitas senhas erradas")));
        login("ninguem", "qualquer").andExpect(jsonPath("$.mensagem").value("Usuário ou senha inválidos"));
    }

    @Test
    void colaboradorUsaOEstoqueMasNaoCadastra() throws Exception {
        String colab = UsuariosDeTeste.token(contexto, "Carla Dias", "carla", Perfil.COLABORADOR);
        String local = como(admin, post("/api/produtos"), """
                {"codigo": "CAB-01", "nome": "Cabo HDMI"}""")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        String estoque = local.replace("/api/produtos", "/api/estoque");

        como(colab, get("/api/produtos"), null).andExpect(status().isOk());
        como(colab, post(estoque + "/entrada"), "{\"quantidade\": 2}").andExpect(status().isOk());
        como(colab, post(estoque + "/saida"), """
                {"quantidade": 1, "destino": "Sala de reunião", "centroCusto": "300 - Comercial"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(1.0));
        // O responsável é quem está logado
        como(colab, get("/api/movimentacoes").param("busca", "CAB-01"), null)
                .andExpect(jsonPath("$[0].responsavel").value("Carla Dias"))
                .andExpect(jsonPath("$[1].responsavel").value("Carla Dias"));

        como(colab, post("/api/produtos"), "{\"codigo\": \"X-1\", \"nome\": \"X\"}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Só administradores podem fazer isso"));
        como(colab, put(local), "{\"codigo\": \"CAB-01\", \"nome\": \"Outro\"}").andExpect(status().isForbidden());
        como(colab, post(estoque + "/ajuste"), "{\"saldoContado\": 9, \"observacao\": \"x\"}")
                .andExpect(status().isForbidden());
        como(colab, get("/api/usuarios"), null).andExpect(status().isForbidden());
        como(colab, post("/api/inventario"), "{\"observacao\": \"x\", \"itens\": []}")
                .andExpect(status().isForbidden());
    }

    @Test
    void inativarOuRedefinirSenhaDerrubaOLogin() throws Exception {
        Integer id = cadastrarBruno(Perfil.COLABORADOR);
        String bruno = token(login("bruno.lima", "provisoria1"));
        como(admin, patch("/api/usuarios/" + id + "/status"), "{\"ativo\": false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
        como(bruno, get("/api/auth/eu"), null).andExpect(status().isUnauthorized());
        login("bruno.lima", "provisoria1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("Usuário inativo. Fale com o administrador"));

        como(admin, patch("/api/usuarios/" + id + "/status"), "{\"ativo\": true}").andExpect(status().isOk());
        bruno = token(login("bruno.lima", "provisoria1"));
        como(admin, post("/api/usuarios/" + id + "/senha"), "{\"senha\": \"outra-provisoria\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trocarSenha").value(true));
        como(bruno, get("/api/auth/eu"), null).andExpect(status().isUnauthorized());
        login("bruno.lima", "outra-provisoria").andExpect(status().isOk());
    }

    @Test
    void sistemaNuncaFicaSemAdministrador() throws Exception {
        String eu = como(admin, get("/api/auth/eu"), null).andReturn().getResponse().getContentAsString();
        Integer meuId = JsonPath.read(eu, "$.id");
        como(admin, patch("/api/usuarios/" + meuId + "/status"), "{\"ativo\": false}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensagem").value("Você não pode inativar o seu próprio usuário"));
        como(admin, put("/api/usuarios/" + meuId), "{\"nome\": \"Ana\", \"perfil\": \"COLABORADOR\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.erros.perfil").exists());
    }

    @Test
    void loginRepetidoEDadosInvalidos() throws Exception {
        cadastrarBruno(Perfil.COLABORADOR);
        como(admin, post("/api/usuarios"), """
                {"nome": "Outro", "login": "bruno.lima", "perfil": "COLABORADOR", "senha": "provisoria1"}""")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.erros.login").value("Já existe um usuário com este login"));
        como(admin, post("/api/usuarios"), """
                {"nome": "", "login": "com espaço", "senha": "123"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.nome").exists())
                .andExpect(jsonPath("$.erros.login").exists())
                .andExpect(jsonPath("$.erros.perfil").exists())
                .andExpect(jsonPath("$.erros.senha").exists());
    }

    @Test
    void sairInvalidaOToken() throws Exception {
        cadastrarBruno(Perfil.ADMIN);
        String bruno = token(login("bruno.lima", "provisoria1"));
        como(bruno, post("/api/auth/logout"), null).andExpect(status().isNoContent());
        como(bruno, get("/api/auth/eu"), null).andExpect(status().isUnauthorized());
    }
}

package com.greca.estoque;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.greca.estoque.acesso.Perfil;
import com.greca.estoque.acesso.UsuariosDeTeste;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** Testa a API pelos endpoints HTTP, com banco H2 em memória. Cada teste desfaz o que gravou. */
@SpringBootTest
@Transactional
class ApiCadastrosTest {

    @Autowired
    private WebApplicationContext contexto;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        String token = UsuariosDeTeste.token(contexto, "Ana Souza", "ana", Perfil.ADMIN);
        mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .defaultRequest(get("/").header("Authorization", UsuariosDeTeste.bearer(token)))
                .build();
    }

    private ResultActions enviar(String metodo, String url, String json) throws Exception {
        var req = switch (metodo) {
            case "POST" -> post(url);
            case "PUT" -> put(url);
            default -> patch(url);
        };
        return mvc.perform(req.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static final String MOUSE = """
            {"codigo": "MOU-001", "nome": "Mouse sem fio", "categoria": "Informática"}""";

    private static final String MOUSE_COM_LINK = """
            {"codigo": "MOU-001", "nome": "Mouse sem fio", "linkCompra": "  https://www.loja.com.br/mouse  "}""";

    @Test
    void cadastraProdutoJaComLinkDeCompra() throws Exception {
        enviar("POST", "/api/produtos", MOUSE_COM_LINK)
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.linkCompra").value("https://www.loja.com.br/mouse"))
                .andExpect(jsonPath("$.saldo").value(0))
                .andExpect(jsonPath("$.unidade").doesNotExist())
                .andExpect(jsonPath("$.estoqueMinimo").doesNotExist());

        mvc.perform(get("/api/produtos").param("busca", "mouse"))
                .andExpect(jsonPath("$[*].linkCompra", hasItem("https://www.loja.com.br/mouse")));
    }

    @Test
    void edicaoTrocaERemoveOLink() throws Exception {
        String location = enviar("POST", "/api/produtos", MOUSE_COM_LINK).andReturn().getResponse().getHeader("Location");

        enviar("PUT", location, MOUSE_COM_LINK.replace("www.loja.com.br/mouse", "outra.com/mouse"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linkCompra").value("https://outra.com/mouse"));

        enviar("PUT", location, MOUSE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linkCompra").doesNotExist());

        // Endpoint só do link continua funcionando
        enviar("PUT", location + "/link", "{\"link\": \"https://loja.com/mouse\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linkCompra").value("https://loja.com/mouse"));
    }

    @Test
    void recusaLinkQueNaoEEnderecoWeb() throws Exception {
        for (String invalido : new String[] {"www.loja.com/mouse", "javascript:alert(1)", "ftp://loja.com/x", "https://loja"}) {
            enviar("POST", "/api/produtos", MOUSE_COM_LINK.replace("  https://www.loja.com.br/mouse  ", invalido))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.erros.linkCompra").exists());
        }
        // Nada foi gravado
        mvc.perform(get("/api/produtos").param("busca", "MOU-001")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void produtoInexistenteDa404() throws Exception {
        mvc.perform(get("/api/produtos/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Produto não encontrado"));
    }

    @Test
    void fornecedoresNaoExistemMais() throws Exception {
        mvc.perform(get("/api/fornecedores")).andExpect(status().isNotFound());
    }

    @Test
    void criaProdutoComCodigoEmMaiusculasEBloqueiaRepetido() throws Exception {
        String produto = """
                {"codigo": "par-001", "nome": "Parafuso 10mm", "categoria": "Fixação"}""";

        enviar("POST", "/api/produtos", produto)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("PAR-001"));

        enviar("POST", "/api/produtos", produto)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.erros.codigo").value("Já existe um produto com este código"));
    }

    @Test
    void edicaoDeProdutoNaoTrocaOCodigo() throws Exception {
        String location = enviar("POST", "/api/produtos", """
                {"codigo": "ABC", "nome": "Original"}""")
                .andReturn().getResponse().getHeader("Location");

        enviar("PUT", location, """
                {"codigo": "OUTRO", "nome": "Novo nome"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("ABC"))
                .andExpect(jsonPath("$.nome").value("Novo nome"));
    }

    @Test
    void exigeCodigoENome() throws Exception {
        enviar("POST", "/api/produtos", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.codigo").exists())
                .andExpect(jsonPath("$.erros.nome").exists());
    }

    @Test
    void liberaCorsParaOFrontend() throws Exception {
        mvc.perform(options("/api/produtos")
                        .header("Origin", "http://localhost:5500")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5500"));

        mvc.perform(options("/api/produtos")
                        .header("Origin", "http://site-estranho.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }
}

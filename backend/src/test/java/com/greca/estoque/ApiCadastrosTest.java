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
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
    }

    private ResultActions enviar(String metodo, String url, String json) throws Exception {
        var req = switch (metodo) {
            case "POST" -> post(url);
            case "PUT" -> put(url);
            default -> patch(url);
        };
        return mvc.perform(req.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static final String FORNECEDOR = """
            {"documento": "11.222.333/0001-81", "razaoSocial": "Distribuidora Alfa Ltda",
             "nomeFantasia": "Alfa", "email": "contato@alfa.com.br"}""";

    @Test
    void criaFornecedorEDevolveFormatado() throws Exception {
        enviar("POST", "/api/fornecedores", FORNECEDOR)
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.documento").value("11222333000181"))
                .andExpect(jsonPath("$.documentoFormatado").value("11.222.333/0001-81"))
                .andExpect(jsonPath("$.ativo").value(true));

        mvc.perform(get("/api/fornecedores").param("busca", "11.222"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].razaoSocial", hasItem("Distribuidora Alfa Ltda")));
    }

    @Test
    void recusaFornecedorComCnpjRepetido() throws Exception {
        enviar("POST", "/api/fornecedores", FORNECEDOR).andExpect(status().isCreated());
        enviar("POST", "/api/fornecedores", FORNECEDOR)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.erros.documento").value("Já existe um fornecedor com este CPF/CNPJ"));
    }

    @Test
    void recusaCnpjInvalidoECamposObrigatorios() throws Exception {
        enviar("POST", "/api/fornecedores", """
                {"documento": "11.222.333/0001-82", "razaoSocial": "X"}""")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.erros.documento").value("CPF/CNPJ inválido"));

        enviar("POST", "/api/fornecedores", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.documento").exists())
                .andExpect(jsonPath("$.erros.razaoSocial").exists());
    }

    @Test
    void inativaEReativaFornecedor() throws Exception {
        String location = enviar("POST", "/api/fornecedores", FORNECEDOR)
                .andReturn().getResponse().getHeader("Location");

        enviar("PATCH", location + "/status", "{\"ativo\": false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        mvc.perform(get("/api/fornecedores").param("status", "inativos"))
                .andExpect(jsonPath("$[*].razaoSocial", hasItem("Distribuidora Alfa Ltda")));
    }

    @Test
    void fornecedorInexistenteDa404() throws Exception {
        mvc.perform(get("/api/fornecedores/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Fornecedor não encontrado"));
    }

    @Test
    void criaProdutoComCodigoEmMaiusculasEBloqueiaRepetido() throws Exception {
        String produto = """
                {"codigo": "par-001", "nome": "Parafuso 10mm", "unidade": "CX",
                 "categoria": "Fixação", "estoqueMinimo": 5}""";

        enviar("POST", "/api/produtos", produto)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("PAR-001"))
                .andExpect(jsonPath("$.saldo").value(0))
                .andExpect(jsonPath("$.abaixoDoMinimo").value(true));

        enviar("POST", "/api/produtos", produto)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.erros.codigo").value("Já existe um produto com este código"));
    }

    @Test
    void edicaoDeProdutoNaoTrocaOCodigo() throws Exception {
        String location = enviar("POST", "/api/produtos", """
                {"codigo": "ABC", "nome": "Original", "unidade": "UN", "estoqueMinimo": 0}""")
                .andReturn().getResponse().getHeader("Location");

        enviar("PUT", location, """
                {"codigo": "OUTRO", "nome": "Novo nome", "unidade": "KG", "estoqueMinimo": 1.5}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("ABC"))
                .andExpect(jsonPath("$.nome").value("Novo nome"))
                .andExpect(jsonPath("$.unidade").value("KG"));
    }

    @Test
    void unidadeInexistenteDaErro400() throws Exception {
        enviar("POST", "/api/produtos", """
                {"codigo": "X1", "nome": "Teste", "unidade": "TONELADA", "estoqueMinimo": 0}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Dados enviados em formato inválido"));
    }

    @Test
    void listaUnidades() throws Exception {
        mvc.perform(get("/api/produtos/unidades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].codigo", hasItem("CX")));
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

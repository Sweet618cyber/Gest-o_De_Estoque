package com.greca.estoque;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/** Entradas, saídas, ajustes e histórico pela API. Cada teste desfaz o que gravou. */
@SpringBootTest
@Transactional
class ApiEstoqueTest {

    @Autowired
    private WebApplicationContext contexto;

    private MockMvc mvc;

    /** Ex.: "/api/estoque/7" */
    private String estoque;
    private String produto;

    @BeforeEach
    void preparar() throws Exception {
        String token = UsuariosDeTeste.token(contexto, "Ana Souza", "ana", Perfil.ADMIN);
        mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .defaultRequest(get("/").header("Authorization", UsuariosDeTeste.bearer(token)))
                .build();
        produto = json(post("/api/produtos"), """
                {"codigo": "MOU-T1", "nome": "Mouse sem fio"}""")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        estoque = produto.replace("/api/produtos", "/api/estoque");
    }

    private ResultActions json(MockHttpServletRequestBuilder req, String corpo) throws Exception {
        return mvc.perform(req.contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private ResultActions entrada(String qtd, String custo) throws Exception {
        return json(post(estoque + "/entrada"), """
                {"quantidade": %s, "custoUnitario": %s, "observacao": "NF 123"}""".formatted(qtd, custo));
    }

    private ResultActions saida(String qtd) throws Exception {
        return json(post(estoque + "/saida"), """
                {"quantidade": %s, "destino": "Sala da diretoria", "centroCusto": "100 - Administrativo",
                 "observacao": "Troca de equipamento"}""".formatted(qtd));
    }

    @Test
    void entradasSomamSaldoECalculamCustoMedio() throws Exception {
        entrada("10", "50.00")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(10.0))
                .andExpect(jsonPath("$.custoMedio").value(50.0));

        // (10 × 50 + 10 × 70) ÷ 20 = 60
        entrada("10", "70.00")
                .andExpect(jsonPath("$.saldo").value(20.0))
                .andExpect(jsonPath("$.custoMedio").value(60.0));
    }

    @Test
    void maisUmSemCustoNaoMudaOCustoMedio() throws Exception {
        entrada("2", "50");
        json(post(estoque + "/entrada"), "{\"quantidade\": 1}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(3.0))
                .andExpect(jsonPath("$.custoMedio").value(50.0));

        mvc.perform(get(estoque + "/movimentacoes"))
                .andExpect(jsonPath("$[0].tipo").value("ENTRADA"))
                .andExpect(jsonPath("$[0].custoUnitario").doesNotExist());
    }

    @Test
    void saidaTiraDoSaldoSemMudarCusto() throws Exception {
        entrada("10", "50");
        saida("6")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(4.0))
                .andExpect(jsonPath("$.custoMedio").value(50.0));
    }

    @Test
    void naoDeixaOSaldoFicarNegativo() throws Exception {
        entrada("3", "50");
        saida("5")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.erros.quantidade").value("Saldo insuficiente: há só 3 em estoque"));
        mvc.perform(get(produto)).andExpect(jsonPath("$.saldo").value(3.0));
    }

    @Test
    void ajusteDeInventarioRegistraADiferenca() throws Exception {
        entrada("10", "50");
        json(post(estoque + "/ajuste"), """
                {"saldoContado": 7, "observacao": "Contagem do mês"}""")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldo").value(7.0));

        mvc.perform(get(estoque + "/movimentacoes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].tipo").value("AJUSTE"))
                .andExpect(jsonPath("$[0].quantidade").value(-3.0))
                .andExpect(jsonPath("$[0].saldoApos").value(7.0))
                .andExpect(jsonPath("$[1].tipo").value("ENTRADA"))
                .andExpect(jsonPath("$[1].custoUnitario").value(50.0))
                .andExpect(jsonPath("$[1].observacao").value("NF 123"));
    }

    @Test
    void ajusteExigeMotivoEValorDiferente() throws Exception {
        json(post(estoque + "/ajuste"), "{\"saldoContado\": 4}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.observacao").exists());

        json(post(estoque + "/ajuste"), "{\"saldoContado\": 0, \"observacao\": \"Contagem\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.erros.saldoContado").exists());
    }

    @Test
    void recusaQuantidadeZeroECustoNegativo() throws Exception {
        entrada("0", "10")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.quantidade").exists());
        entrada("1", "-1")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.custoUnitario").exists());
    }

    @Test
    void produtoInativoNaoMovimenta() throws Exception {
        json(patch(produto + "/status"), "{\"ativo\": false}").andExpect(status().isOk());
        entrada("1", "1").andExpect(status().isUnprocessableContent());
    }

    @Test
    void produtoInexistenteDa404() throws Exception {
        json(post("/api/estoque/999999/entrada"), "{\"quantidade\": 1, \"custoUnitario\": 1}")
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/estoque/999999/movimentacoes")).andExpect(status().isNotFound());
    }

    @Test
    void quantidadeTemQueSerInteira() throws Exception {
        entrada("1.5", "10")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.quantidade").value("Use números inteiros"));
    }

    @Test
    void saidaExigeDestinoECentroDeCusto() throws Exception {
        entrada("5", "10");
        json(post(estoque + "/saida"), "{\"quantidade\": 1, \"destino\": \" \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.destino").value("Informe para onde o item vai"))
                .andExpect(jsonPath("$.erros.centroCusto").value("Informe o centro de custo"));
        // Nada saiu
        mvc.perform(get(produto)).andExpect(jsonPath("$.saldo").value(5.0));
    }

    @Test
    void registroGeralMostraEntradasESaidasComJustificativa() throws Exception {
        entrada("5", "10");
        saida("2").andExpect(status().isOk());

        mvc.perform(get("/api/movimentacoes").param("busca", "MOU-T1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].tipo").value("SAIDA"))
                .andExpect(jsonPath("$[0].produtoNome").value("Mouse sem fio"))
                .andExpect(jsonPath("$[0].quantidade").value(-2.0))
                .andExpect(jsonPath("$[0].destino").value("Sala da diretoria"))
                .andExpect(jsonPath("$[0].centroCusto").value("100 - Administrativo"))
                .andExpect(jsonPath("$[0].responsavel").value("Ana Souza"))
                .andExpect(jsonPath("$[1].tipo").value("ENTRADA"));

        // Filtro por tipo e busca pelo CC
        mvc.perform(get("/api/movimentacoes").param("tipo", "entrada").param("busca", "MOU-T1"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].tipo").value("ENTRADA"));
        mvc.perform(get("/api/movimentacoes").param("busca", "administrativo"))
                .andExpect(jsonPath("$[0].centroCusto").value("100 - Administrativo"));

        // Período: hoje entra, amanhã não
        String hoje = java.time.LocalDate.now().toString();
        String amanha = java.time.LocalDate.now().plusDays(1).toString();
        mvc.perform(get("/api/movimentacoes").param("busca", "MOU-T1").param("de", hoje).param("ate", hoje))
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/movimentacoes").param("busca", "MOU-T1").param("de", amanha))
                .andExpect(jsonPath("$.length()").value(0));

        mvc.perform(get("/api/movimentacoes/sugestoes"))
                .andExpect(jsonPath("$.centrosCusto[0]").value("100 - Administrativo"));
    }

    @Test
    void periodoInvertidoETipoInvalidoDaoErro() throws Exception {
        mvc.perform(get("/api/movimentacoes").param("de", "2026-12-10").param("ate", "2026-12-01"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.erros.ate").exists());
        mvc.perform(get("/api/movimentacoes").param("tipo", "doacao"))
                .andExpect(status().isUnprocessableContent());
    }
}

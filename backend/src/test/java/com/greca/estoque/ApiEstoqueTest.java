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

    @Test
    void exportaOsRegistrosParaExcel() throws Exception {
        entrada("5", "10");
        saida("2").andExpect(status().isOk());
        saida("1").andExpect(status().isOk());

        var resposta = mvc.perform(get("/api/movimentacoes/exportar").param("busca", "MOU-T1"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Content-Disposition", org.hamcrest.Matchers.containsString("entradas-e-saidas")))
                .andReturn().getResponse();

        try (var pasta = new org.apache.poi.xssf.usermodel.XSSFWorkbook(
                new java.io.ByteArrayInputStream(resposta.getContentAsByteArray()))) {
            var abas = java.util.List.of(pasta.getSheetName(0), pasta.getSheetName(1), pasta.getSheetName(2));
            org.junit.jupiter.api.Assertions.assertEquals(
                    java.util.List.of("Entradas e Saídas", "Saídas por CC", "Informações"), abas);

            var registros = pasta.getSheetAt(0);
            org.junit.jupiter.api.Assertions.assertEquals("Data", registros.getRow(0).getCell(0).getStringCellValue());
            org.junit.jupiter.api.Assertions.assertEquals(3, registros.getLastRowNum(), "3 registros + cabeçalho");
            var ultimaSaida = registros.getRow(1);
            org.junit.jupiter.api.Assertions.assertEquals("Saída", ultimaSaida.getCell(1).getStringCellValue());
            org.junit.jupiter.api.Assertions.assertEquals("Mouse sem fio", ultimaSaida.getCell(3).getStringCellValue());
            org.junit.jupiter.api.Assertions.assertEquals(-1.0, ultimaSaida.getCell(4).getNumericCellValue());
            org.junit.jupiter.api.Assertions.assertEquals("100 - Administrativo", ultimaSaida.getCell(6).getStringCellValue());
            org.junit.jupiter.api.Assertions.assertEquals("Ana Souza", ultimaSaida.getCell(7).getStringCellValue());
            // A data vai como data de verdade (dá para filtrar e ordenar no Excel)
            org.junit.jupiter.api.Assertions.assertNotNull(ultimaSaida.getCell(0).getLocalDateTimeCellValue());

            var porCc = pasta.getSheetAt(1);
            org.junit.jupiter.api.Assertions.assertEquals("100 - Administrativo", porCc.getRow(1).getCell(0).getStringCellValue());
            org.junit.jupiter.api.Assertions.assertEquals(3.0, porCc.getRow(1).getCell(1).getNumericCellValue(), "itens");
            org.junit.jupiter.api.Assertions.assertEquals(2.0, porCc.getRow(1).getCell(2).getNumericCellValue(), "saídas");
            org.junit.jupiter.api.Assertions.assertEquals("Total", porCc.getRow(2).getCell(0).getStringCellValue());

            var info = pasta.getSheetAt(2);
            org.junit.jupiter.api.Assertions.assertEquals("Ana Souza", info.getRow(6).getCell(1).getStringCellValue());
        }
    }

    @Test
    void textoQueComecaComIgualNaoViraFormulaNoExcel() throws Exception {
        entrada("1", "10");
        json(post(estoque + "/saida"), """
                {"quantidade": 1, "destino": "=1+1", "centroCusto": "=HYPERLINK(\\"x\\")"}""")
                .andExpect(status().isOk());
        byte[] arquivo = mvc.perform(get("/api/movimentacoes/exportar").param("busca", "MOU-T1"))
                .andReturn().getResponse().getContentAsByteArray();
        try (var pasta = new org.apache.poi.xssf.usermodel.XSSFWorkbook(new java.io.ByteArrayInputStream(arquivo))) {
            var celula = pasta.getSheetAt(0).getRow(1).getCell(5);
            org.junit.jupiter.api.Assertions.assertEquals(org.apache.poi.ss.usermodel.CellType.STRING, celula.getCellType());
            org.junit.jupiter.api.Assertions.assertEquals("=1+1", celula.getStringCellValue());
        }
    }

    /** Cria outro produto e devolve o id. */
    private String outroProduto(String codigo) throws Exception {
        String local = json(post("/api/produtos"), """
                {"codigo": "%s", "nome": "Produto %s"}""".formatted(codigo, codigo))
                .andReturn().getResponse().getHeader("Location");
        return local.substring(local.lastIndexOf('/') + 1);
    }

    private String idDoMouse() {
        return produto.substring(produto.lastIndexOf('/') + 1);
    }

    @Test
    void inventarioAjustaSoQuemTemDiferenca() throws Exception {
        entrada("5", "10");
        String teclado = outroProduto("TEC-T1");

        json(post("/api/inventario"), """
                {"observacao": "Inventário de dezembro", "itens": [
                  {"produtoId": %s, "saldoContado": 3, "saldoNaTela": 5},
                  {"produtoId": %s, "saldoContado": 0, "saldoNaTela": 0}
                ]}""".formatted(idDoMouse(), teclado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conferidos").value(2))
                .andExpect(jsonPath("$.ajustados.length()").value(1))
                .andExpect(jsonPath("$.ajustados[0].codigo").value("MOU-T1"))
                .andExpect(jsonPath("$.ajustados[0].antes").value(5.0))
                .andExpect(jsonPath("$.ajustados[0].depois").value(3.0))
                .andExpect(jsonPath("$.ajustados[0].diferenca").value(-2.0));

        mvc.perform(get(produto)).andExpect(jsonPath("$.saldo").value(3.0));
        mvc.perform(get("/api/movimentacoes").param("tipo", "ajuste").param("busca", "MOU-T1"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].quantidade").value(-2.0))
                .andExpect(jsonPath("$[0].observacao").value("Inventário de dezembro"))
                .andExpect(jsonPath("$[0].responsavel").value("Ana Souza"));
    }

    @Test
    void inventarioRecusaTudoSeOEstoqueMudouDuranteAContagem() throws Exception {
        entrada("5", "10");
        String teclado = outroProduto("TEC-T2");
        // A tela mostrava 4, mas alguém deu entrada e agora são 5
        json(post("/api/inventario"), """
                {"observacao": "Contagem", "itens": [
                  {"produtoId": %s, "saldoContado": 7, "saldoNaTela": 0},
                  {"produtoId": %s, "saldoContado": 2, "saldoNaTela": 4}
                ]}""".formatted(teclado, idDoMouse()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.containsString("Mouse sem fio (era 4, agora 5)")));
        // Nada foi gravado: nem o teclado, que estava certo
        mvc.perform(get("/api/produtos/" + teclado)).andExpect(jsonPath("$.saldo").value(0));
        mvc.perform(get(produto)).andExpect(jsonPath("$.saldo").value(5.0));
    }

    @Test
    void inventarioValidaOsDados() throws Exception {
        json(post("/api/inventario"), """
                {"observacao": " ", "itens": []}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.observacao").exists())
                .andExpect(jsonPath("$.erros.itens").value("Conte pelo menos um produto"));
        json(post("/api/inventario"), """
                {"observacao": "x", "itens": [{"produtoId": %s, "saldoContado": -1, "saldoNaTela": 0}]}"""
                .formatted(idDoMouse()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros['itens[0].saldoContado']").value("A quantidade contada não pode ser negativa"));
        json(post("/api/inventario"), """
                {"observacao": "x", "itens": [
                  {"produtoId": %1$s, "saldoContado": 1, "saldoNaTela": 0},
                  {"produtoId": %1$s, "saldoContado": 2, "saldoNaTela": 0}]}""".formatted(idDoMouse()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensagem").value("O mesmo produto apareceu duas vezes na contagem"));
    }

    @Test
    void painelMostraOMesEOQuePrecisaComprar() throws Exception {
        entrada("5", "10");
        saida("2").andExpect(status().isOk());
        saida("1").andExpect(status().isOk());
        json(post("/api/produtos"), """
                {"codigo": "TEC-P1", "nome": "Teclado do painel", "linkCompra": "https://www.loja.com.br/teclado"}""")
                .andExpect(status().isCreated());

        mvc.perform(get("/api/painel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mes").value(org.hamcrest.Matchers.containsString(String.valueOf(java.time.LocalDate.now().getYear()))))
                .andExpect(jsonPath("$.produtosAtivos").value(2))
                .andExpect(jsonPath("$.semEstoque").value(1))
                .andExpect(jsonPath("$.precisaComprar[0].codigo").value("TEC-P1"))
                .andExpect(jsonPath("$.precisaComprar[0].linkCompra").value("https://www.loja.com.br/teclado"))
                .andExpect(jsonPath("$.entradasNoMes").value(5.0))
                .andExpect(jsonPath("$.saidasNoMes").value(3.0))
                .andExpect(jsonPath("$.movimentacoesNoMes").value(3))
                .andExpect(jsonPath("$.saidasPorCc[0].centroCusto").value("100 - Administrativo"))
                .andExpect(jsonPath("$.saidasPorCc[0].itens").value(3.0))
                .andExpect(jsonPath("$.saidasPorCc[0].saidas").value(2))
                .andExpect(jsonPath("$.ultimas.length()").value(3))
                .andExpect(jsonPath("$.ultimas[0].tipo").value("SAIDA"));
    }
}

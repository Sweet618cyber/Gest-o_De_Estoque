package com.greca.estoque.estoque;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Monta a planilha do Excel (.xlsx) do registro de entradas e saídas, com três abas:
 * os registros, o total de saídas por centro de custo e os filtros usados.
 * Textos entram sempre como texto (nunca como fórmula), então nada digitado no sistema vira fórmula no Excel.
 */
final class PlanilhaMovimentacoes {

    private static final byte[] LARANJA_GRECA = {(byte) 0xEA, (byte) 0x58, (byte) 0x0C};
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Filtros da tela, para registrar na aba "Informações". */
    record Filtros(String tipo, String busca, LocalDate de, LocalDate ate, String geradoPor) {
    }

    private PlanilhaMovimentacoes() {
    }

    static byte[] gerar(List<MovimentacaoResponse> registros, Filtros filtros) {
        try (XSSFWorkbook pasta = new XSSFWorkbook(); ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            Estilos estilos = new Estilos(pasta);
            abaRegistros(pasta, estilos, registros);
            abaSaidasPorCc(pasta, estilos, registros);
            abaInformacoes(pasta, estilos, registros, filtros);
            pasta.write(saida);
            return saida.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível gerar a planilha", e);
        }
    }

    private static void abaRegistros(XSSFWorkbook pasta, Estilos e, List<MovimentacaoResponse> registros) {
        Sheet aba = pasta.createSheet("Entradas e Saídas");
        String[] titulos = {"Data", "Tipo", "Código", "Produto", "Quantidade", "Para onde", "CC", "Responsável", "Observação"};
        int[] larguras = {18, 10, 14, 34, 12, 32, 24, 24, 40};
        cabecalho(aba, e, titulos, larguras);

        int linha = 1;
        for (MovimentacaoResponse m : registros) {
            Row r = aba.createRow(linha++);
            data(r, 0, m.criadoEm(), e.dataHora);
            texto(r, 1, nomeDoTipo(m.tipo()));
            texto(r, 2, m.produtoCodigo());
            texto(r, 3, m.produtoNome());
            numero(r, 4, m.quantidade(), e.inteiro);
            texto(r, 5, m.destino());
            texto(r, 6, m.centroCusto());
            texto(r, 7, m.responsavel());
            texto(r, 8, m.observacao());
        }
        if (!registros.isEmpty()) {
            aba.setAutoFilter(new CellRangeAddress(0, registros.size(), 0, titulos.length - 1));
        }
    }

    /** Quanto saiu para cada centro de custo no período (mais itens primeiro), com o total no fim. */
    private static void abaSaidasPorCc(XSSFWorkbook pasta, Estilos e, List<MovimentacaoResponse> registros) {
        Sheet aba = pasta.createSheet("Saídas por CC");
        cabecalho(aba, e, new String[] {"Centro de custo (CC)", "Itens que saíram", "Nº de saídas"}, new int[] {34, 18, 14});

        Map<String, long[]> porCc = new LinkedHashMap<>();
        for (MovimentacaoResponse m : registros) {
            if (m.tipo() != TipoMovimentacao.SAIDA) {
                continue;
            }
            String cc = m.centroCusto() == null || m.centroCusto().isBlank() ? "(sem CC)" : m.centroCusto();
            long[] soma = porCc.computeIfAbsent(cc, c -> new long[2]);
            soma[0] += m.quantidade().abs().longValue();
            soma[1]++;
        }

        int linha = 1;
        long totalItens = 0;
        long totalSaidas = 0;
        for (Map.Entry<String, long[]> cc : porCc.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0])).toList()) {
            Row r = aba.createRow(linha++);
            texto(r, 0, cc.getKey());
            numero(r, 1, BigDecimal.valueOf(cc.getValue()[0]), e.inteiro);
            numero(r, 2, BigDecimal.valueOf(cc.getValue()[1]), e.inteiro);
            totalItens += cc.getValue()[0];
            totalSaidas += cc.getValue()[1];
        }
        Row total = aba.createRow(linha);
        Cell rotulo = total.createCell(0);
        rotulo.setCellValue("Total");
        rotulo.setCellStyle(e.total);
        numero(total, 1, BigDecimal.valueOf(totalItens), e.totalInteiro);
        numero(total, 2, BigDecimal.valueOf(totalSaidas), e.totalInteiro);
    }

    private static void abaInformacoes(XSSFWorkbook pasta, Estilos e, List<MovimentacaoResponse> registros, Filtros f) {
        Sheet aba = pasta.createSheet("Informações");
        aba.setColumnWidth(0, 22 * 256);
        aba.setColumnWidth(1, 40 * 256);
        String[][] linhas = {
                {"Relatório", "Entradas e Saídas do estoque — Greca"},
                {"Período", periodo(f.de(), f.ate())},
                {"Tipo", f.tipo()},
                {"Busca", f.busca() == null || f.busca().isBlank() ? "(nenhuma)" : f.busca().trim()},
                {"Registros", String.valueOf(registros.size())},
                {"Gerado em", LocalDateTime.now().format(DATA_HORA)},
                {"Gerado por", f.geradoPor()},
        };
        for (int i = 0; i < linhas.length; i++) {
            Row r = aba.createRow(i);
            Cell rotulo = r.createCell(0);
            rotulo.setCellValue(linhas[i][0]);
            rotulo.setCellStyle(e.rotulo);
            texto(r, 1, linhas[i][1]);
        }
    }

    static String periodo(LocalDate de, LocalDate ate) {
        if (de == null && ate == null) {
            return "Todo o histórico";
        }
        return (de != null ? de.format(DATA) : "início") + " a " + (ate != null ? ate.format(DATA) : "hoje");
    }

    static String nomeDoTipo(TipoMovimentacao tipo) {
        return switch (tipo) {
            case ENTRADA -> "Entrada";
            case SAIDA -> "Saída";
            case AJUSTE -> "Ajuste";
        };
    }

    private static void cabecalho(Sheet aba, Estilos e, String[] titulos, int[] larguras) {
        Row r = aba.createRow(0);
        for (int i = 0; i < titulos.length; i++) {
            Cell c = r.createCell(i);
            c.setCellValue(titulos[i]);
            c.setCellStyle(e.cabecalho);
            aba.setColumnWidth(i, larguras[i] * 256);
        }
        aba.createFreezePane(0, 1);
    }

    private static void texto(Row r, int coluna, String valor) {
        if (valor != null && !valor.isBlank()) {
            r.createCell(coluna).setCellValue(valor);
        }
    }

    private static void numero(Row r, int coluna, BigDecimal valor, CellStyle estilo) {
        Cell c = r.createCell(coluna);
        c.setCellValue(valor == null ? 0 : valor.doubleValue());
        c.setCellStyle(estilo);
    }

    private static void data(Row r, int coluna, LocalDateTime valor, CellStyle estilo) {
        Cell c = r.createCell(coluna);
        c.setCellValue(valor);
        c.setCellStyle(estilo);
    }

    /** Estilos criados uma vez por planilha (o Excel tem limite de estilos). */
    private static final class Estilos {
        final CellStyle cabecalho;
        final CellStyle dataHora;
        final CellStyle inteiro;
        final CellStyle rotulo;
        final CellStyle total;
        final CellStyle totalInteiro;

        Estilos(XSSFWorkbook pasta) {
            Font branca = pasta.createFont();
            branca.setBold(true);
            branca.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            XSSFCellStyle cab = pasta.createCellStyle();
            cab.setFont(branca);
            cab.setFillForegroundColor(new XSSFColor(LARANJA_GRECA, null));
            cab.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            cabecalho = cab;

            dataHora = pasta.createCellStyle();
            dataHora.setDataFormat(pasta.createDataFormat().getFormat("dd/mm/yyyy hh:mm"));

            inteiro = pasta.createCellStyle();
            inteiro.setDataFormat(pasta.createDataFormat().getFormat("#,##0;-#,##0"));

            Font negrito = pasta.createFont();
            negrito.setBold(true);
            rotulo = pasta.createCellStyle();
            rotulo.setFont(negrito);

            total = pasta.createCellStyle();
            total.setFont(negrito);
            total.setBorderTop(BorderStyle.THIN);
            totalInteiro = pasta.createCellStyle();
            totalInteiro.cloneStyleFrom(inteiro);
            totalInteiro.setFont(negrito);
            totalInteiro.setBorderTop(BorderStyle.THIN);
        }
    }
}

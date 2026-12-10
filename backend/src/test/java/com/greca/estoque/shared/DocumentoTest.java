package com.greca.estoque.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DocumentoTest {

    @Test
    void aceitaCpfValido() {
        assertTrue(Documento.valido("529.982.247-25"));
    }

    @Test
    void aceitaCnpjNumericoValido() {
        assertTrue(Documento.valido("11.222.333/0001-81"));
    }

    @Test
    void aceitaCnpjAlfanumericoValido() {
        // exemplo publicado pela Receita Federal
        assertTrue(Documento.valido("12.ABC.345/01DE-35"));
        assertTrue(Documento.valido("12abc34501de35"));
    }

    @Test
    void recusaDigitoErrado() {
        assertFalse(Documento.valido("529.982.247-26"));
        assertFalse(Documento.valido("11.222.333/0001-82"));
        assertFalse(Documento.valido("12.ABC.345/01DE-36"));
    }

    @Test
    void recusaRepetidosETamanhoErrado() {
        assertFalse(Documento.valido("111.111.111-11"));
        assertFalse(Documento.valido("00.000.000/0000-00"));
        assertFalse(Documento.valido("123"));
        assertFalse(Documento.valido(null));
    }

    @Test
    void formata() {
        assertEquals("11.222.333/0001-81", Documento.formatar("11222333000181"));
        assertEquals("529.982.247-25", Documento.formatar("52998224725"));
    }
}

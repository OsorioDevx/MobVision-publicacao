package br.com.mobvision.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RetanguloTest {
    @Test
    void calculaIntersecaoParcialNasDuasDimensoes() {
        Retangulo regiao = new Retangulo(10, 20, 10, 10);
        Retangulo caixa = new Retangulo(16, 25, 8, 8);

        assertEquals(20, regiao.areaIntersecao(caixa));
        assertEquals(20, caixa.areaIntersecao(regiao));
        assertEquals(0.20, regiao.fracaoCobertaPor(caixa));
    }

    @Test
    void dividePelaAreaDaRegiaoMesmoComUmaCaixaMaior() {
        Retangulo regiao = new Retangulo(10, 20, 10, 10);
        Retangulo caixa = new Retangulo(5, 15, 20, 20);

        assertEquals(100, regiao.areaIntersecao(caixa));
        assertEquals(1.0, regiao.fracaoCobertaPor(caixa));
        assertEquals(0.25, caixa.fracaoCobertaPor(regiao));
    }

    @ParameterizedTest
    @CsvSource({"30, 30", "20, 10", "10, 20", "20, 20"})
    void intersecaoTemAreaZeroQuandoAsCaixasEstaoSeparadasOuSoSeTocam(int x, int y) {
        Retangulo regiao = new Retangulo(10, 10, 10, 10);

        assertEquals(0, regiao.areaIntersecao(new Retangulo(x, y, 10, 10)));
    }

    @Test
    void consideraAIntersecaoQuandoACaixaComecaForaDaImagem() {
        Retangulo regiao = new Retangulo(0, 0, 10, 10);
        Retangulo caixa = new Retangulo(-5, -5, 10, 10);

        assertEquals(25, regiao.areaIntersecao(caixa));
        assertFalse(caixa.cabeNaImagem(10, 10));
        assertTrue(regiao.cabeNaImagem(10, 10));
    }

    @ParameterizedTest
    @CsvSource({"0, 10", "10, 0", "-1, 10", "10, -1"})
    void rejeitaDimensoesQueNaoFormamUmRetangulo(int largura, int altura) {
        assertThrows(IllegalArgumentException.class, () -> new Retangulo(0, 0, largura, altura));
    }

    @Test
    void preservaAreasEArestasQueUltrapassamOLimiteDeUmInt() {
        Retangulo regiao = new Retangulo(0, 0, 100_000, 100_000);
        Retangulo caixa = new Retangulo(Integer.MAX_VALUE - 1, 0, 10, 10);

        assertEquals(10_000_000_000L, regiao.areaIntersecao(regiao));
        assertFalse(caixa.cabeNaImagem(Integer.MAX_VALUE, 100));
    }
}

package br.com.mobvision.visual;

import br.com.mobvision.domain.Retangulo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnquadramentoImagemTest {
    @Test
    void converteASelecaoDaRampaDeWinooskiParaOsPixelsDaFoto() {
        EnquadramentoImagem ajuste = EnquadramentoImagem.centralizar(1360, 1024, 800, 512);

        assertEquals(60, ajuste.esquerda());
        assertEquals(0.5, ajuste.escala());
        assertEquals(new Retangulo(215, 192, 1000, 325),
                ajuste.regiao(167.5, 96, 667.5, 258.5).orElseThrow());
    }

    @Test
    void aceitaArrastarNoSentidoInversoComMargensVerticais() {
        EnquadramentoImagem ajuste = EnquadramentoImagem.centralizar(1360, 1024, 680, 720);

        assertEquals(104, ajuste.topo());
        assertEquals(new Retangulo(215, 192, 1000, 325),
                ajuste.regiao(607.5, 362.5, 107.5, 200).orElseThrow());
    }

    @Test
    void reconheceMargensERecortaUmaSelecaoQuePassaDaFoto() {
        EnquadramentoImagem ajuste = EnquadramentoImagem.centralizar(100, 200, 300, 200);

        assertFalse(ajuste.contem(99, 50));
        assertTrue(ajuste.contem(100, 0));
        assertEquals(new Retangulo(5, 10, 95, 190), ajuste.regiao(105, 10, 300, 222).orElseThrow());
    }

    @Test
    void naoCriaUmaRegiaoQuandoOUsuarioApenasClicaOuArrastaEmLinhaReta() {
        EnquadramentoImagem ajuste = EnquadramentoImagem.centralizar(100, 100, 400, 400);

        assertTrue(ajuste.regiao(50, 50, 50, 50).isEmpty());
        assertTrue(ajuste.regiao(50, 50, 50, 90).isEmpty());
    }

    @Test
    void arredondaAsBordasParaIncluirOsPixelsParcialmenteSelecionados() {
        EnquadramentoImagem ajuste = EnquadramentoImagem.centralizar(100, 80, 200, 160);

        assertEquals(new Retangulo(5, 10, 3, 3), ajuste.regiao(11, 21, 15, 25).orElseThrow());
    }
}

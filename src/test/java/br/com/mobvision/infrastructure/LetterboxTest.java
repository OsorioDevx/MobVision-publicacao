package br.com.mobvision.infrastructure;

import br.com.mobvision.domain.Retangulo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LetterboxTest {
    @Test
    void removeMargensVerticaisERestauraACaixaDeUmaImagemHorizontal() {
        Letterbox ajuste = Letterbox.ajustar(1280, 720, 640);

        assertEquals(140, ajuste.margemSuperior());
        assertEquals(new Retangulo(100, 80, 300, 160),
                ajuste.caixaNaImagemOriginal(50, 180, 200, 260).orElseThrow());
    }

    @Test
    void removeMargensHorizontaisERestauraACaixaDeUmaImagemVertical() {
        Letterbox ajuste = Letterbox.ajustar(720, 1280, 640);

        assertEquals(140, ajuste.margemEsquerda());
        assertEquals(new Retangulo(100, 80, 300, 160),
                ajuste.caixaNaImagemOriginal(190, 40, 340, 120).orElseThrow());
    }

    @Test
    void recortaNasBordasMesmoComRedimensionamentoArredondadoEMargemImpar() {
        Letterbox ajuste = Letterbox.ajustar(1000, 501, 640);

        assertEquals(321, ajuste.alturaAjustada());
        assertEquals(159, ajuste.margemSuperior());
        assertEquals(new Retangulo(0, 0, 1000, 501),
                ajuste.caixaNaImagemOriginal(-3, 150, 645, 480).orElseThrow());
        assertTrue(ajuste.caixaNaImagemOriginal(10, 50, 100, 150).isEmpty());
    }
}

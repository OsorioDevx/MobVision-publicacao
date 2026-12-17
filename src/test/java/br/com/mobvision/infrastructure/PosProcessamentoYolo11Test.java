package br.com.mobvision.infrastructure;

import br.com.mobvision.domain.Deteccao;
import br.com.mobvision.domain.Retangulo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PosProcessamentoYolo11Test {
    @Test
    void escolheAClasseComMaiorEscoreEConsideraConfiancaIgualAoLimite() {
        float[][] saida = new float[84][2];
        saida[0] = new float[]{100, 200};
        saida[1] = new float[]{200, 200};
        saida[2] = new float[]{50, 50};
        saida[3] = new float[]{60, 60};
        saida[6] = new float[]{0.25f, 0.49f}; // car
        saida[9] = new float[]{0.50f, 0.40f}; // bus

        List<Deteccao> deteccoes = PosProcessamentoYolo11.interpretar(saida, Letterbox.ajustar(640, 640, 640), 0.50);

        assertEquals(List.of(new Deteccao("bus", 0.50, new Retangulo(75, 170, 50, 60))), deteccoes);
    }

    @Test
    void suprimeCaixaMenosConfiavelDaMesmaClasseEMantemOutrasCaixas() {
        float[][] saida = new float[84][4];
        saida[0] = new float[]{101, 100, 300, 100};
        saida[1] = new float[]{100, 100, 100, 100};
        saida[2] = new float[]{50, 50, 50, 50};
        saida[3] = new float[]{50, 50, 50, 50};
        saida[6] = new float[]{0.50f, 1f, 0.75f, 0f}; // car
        saida[9] = new float[]{0f, 0f, 0f, 0.875f}; // bus

        List<Deteccao> deteccoes = PosProcessamentoYolo11.interpretar(saida, Letterbox.ajustar(640, 640, 640), 0.50);

        assertEquals(List.of(
                new Deteccao("car", 1, new Retangulo(75, 75, 50, 50)),
                new Deteccao("bus", 0.875, new Retangulo(75, 75, 50, 50)),
                new Deteccao("car", 0.75, new Retangulo(275, 75, 50, 50))), deteccoes);
    }
}

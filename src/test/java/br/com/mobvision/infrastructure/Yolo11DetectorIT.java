package br.com.mobvision.infrastructure;

import br.com.mobvision.application.AnalisadorObstrucao;
import br.com.mobvision.application.ResultadoAnalise;
import br.com.mobvision.domain.CriteriosObstrucao;
import br.com.mobvision.domain.Retangulo;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Locale;

import static br.com.mobvision.application.ResultadoAnalise.Estado.POSSIVEL_OBSTRUCAO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Yolo11DetectorIT {
    @Test
    void detectaOnibusEmCpuEConfereACaixaNaFotoOriginal() throws Exception {
        Path modelo = Path.of(System.getProperty("mobvision.modelo", "models/yolo11n.onnx"));
        Path foto = Path.of(System.getProperty("mobvision.imagem", "target/integracao/onibus.jpg"));
        // Referência aproximada medida visualmente na foto, em pixels da imagem de 4032 × 3024.
        Retangulo referencia = new Retangulo(0, 624, 2400, 1578);
        Retangulo regiaoTeste = new Retangulo(600, 1200, 900, 600);
        CriteriosObstrucao criterios = CriteriosObstrucao.padrao();

        try (ImagemOpenCv imagem = ImagemOpenCv.abrir(foto);
             Yolo11Detector yolo = new Yolo11Detector(modelo)) {
            assertEquals(4032, imagem.largura());
            assertEquals(3024, imagem.altura());
            ResultadoAnalise resultado = new AnalisadorObstrucao(criterios).analisar(
                    imagem.largura(), imagem.altura(), regiaoTeste,
                    yolo.paraImagem(imagem, criterios.confiancaMinima()));

            assertEquals(POSSIVEL_OBSTRUCAO, resultado.estado(), resultado::toString);
            ResultadoAnalise.Obstrucao onibus = resultado.obstrucoes().stream()
                    .filter(obstrucao -> obstrucao.deteccao().categoria().equals("bus"))
                    .findFirst().orElseThrow(() -> new AssertionError(resultado));
            Retangulo caixa = onibus.deteccao().caixa();
            assertTrue(caixa.cabeNaImagem(imagem.largura(), imagem.altura()), caixa::toString);
            assertTrue(referencia.fracaoCobertaPor(caixa) >= 0.80, caixa::toString);
            assertTrue(caixa.fracaoCobertaPor(referencia) >= 0.80, caixa::toString);
            System.out.printf(Locale.ROOT, "YOLO11n CPU | bus | confiança %.2f%% | %s | cobertura %.2f%%%n",
                    onibus.deteccao().confianca() * 100, caixa, onibus.cobertura() * 100);
        }
    }
}

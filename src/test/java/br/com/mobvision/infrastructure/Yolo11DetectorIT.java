package br.com.mobvision.infrastructure;

import br.com.mobvision.application.ResultadoAnalise;
import br.com.mobvision.domain.CriteriosObstrucao;
import br.com.mobvision.domain.Deteccao;
import br.com.mobvision.domain.Retangulo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static br.com.mobvision.application.ResultadoAnalise.Estado.LIVRE;
import static br.com.mobvision.application.ResultadoAnalise.Estado.POSSIVEL_OBSTRUCAO;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

        try (ImagemOpenCv imagem = ImagemOpenCv.abrir(foto)) {
            assertEquals(4032, imagem.largura());
            assertEquals(3024, imagem.altura());
            ResultadoAnalise resultado = AnaliseComYolo.analisar(imagem, regiaoTeste, modelo, criterios);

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

    @Test
    void analisaACopiaDaFotoDeWinooskiDepoisDeFecharAImagemOriginal() throws Exception {
        Path modelo = Path.of(System.getProperty("mobvision.modelo", AnaliseComYolo.MODELO_PADRAO.toString()));
        Retangulo rampa = new Retangulo(215, 192, 1000, 325);
        ImagemOpenCv copia;
        try (ImagemOpenCv original = ImagemOpenCv.abrir(Path.of("examples/input/rampa-winooski.jpg"))) {
            copia = original.copiar();
        }

        try (copia) {
            ResultadoAnalise resultado = AnaliseComYolo.analisar(copia, rampa, modelo, CriteriosObstrucao.padrao());

            assertEquals(LIVRE, resultado.estado(), resultado::toString);
            assertEquals(List.of("car", "car"), resultado.deteccoes().stream().map(Deteccao::categoria).toList());
            assertTrue(resultado.deteccoes().stream().noneMatch(deteccao -> rampa.areaIntersecao(deteccao.caixa()) > 0));
        }
    }

    @Test
    void exportaWinooskiComARegiaoMarcadaESemSubstituirUmaSaidaExistente(@TempDir Path pasta) throws Exception {
        Path modelo = Path.of(System.getProperty("mobvision.modelo", AnaliseComYolo.MODELO_PADRAO.toString()));
        Path destino = pasta.resolve("winooski-anotada.png");
        Retangulo rampa = new Retangulo(215, 192, 1000, 325);

        try (ImagemOpenCv foto = ImagemOpenCv.abrir(Path.of("examples/input/rampa-winooski.jpg"))) {
            ResultadoAnalise resultado = AnaliseComYolo.analisar(foto, rampa, modelo, CriteriosObstrucao.padrao());
            assertEquals(LIVRE, resultado.estado());
            assertFalse(Files.exists(destino));

            AnotadorOpenCv.salvar(foto, rampa, resultado, destino);
            var exportada = ImageIO.read(destino.toFile());
            assertEquals(foto.largura(), exportada.getWidth());
            assertEquals(foto.altura(), exportada.getHeight());
            assertEquals(0xFF00E6FF, exportada.getRGB(rampa.x(), 300));

            byte[] conteudo = Files.readAllBytes(destino);
            assertThrows(IOException.class, () -> AnotadorOpenCv.salvar(foto, rampa, resultado, destino));
            assertArrayEquals(conteudo, Files.readAllBytes(destino));
        }
    }
}

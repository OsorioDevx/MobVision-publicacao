package br.com.mobvision.infrastructure;

import br.com.mobvision.domain.Retangulo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicInteger;

import static br.com.mobvision.application.ResultadoAnalise.Estado.POSSIVEL_OBSTRUCAO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnabledIfSystemProperty(named = "mobvision.video", matches = ".+")
class VideoRealIT {
    private static final Retangulo RAMPA = new Retangulo(690, 660, 435, 330);
    private final Path arquivo = Path.of(System.getProperty("mobvision.video"));
    private final Path modelo = Path.of(System.getProperty("mobvision.modelo", AnaliseComYolo.MODELO_PADRAO.toString()));

    @Test
    void analisaARegiaoDaRampaEExportaSomenteQuandoSolicitado(@TempDir Path pasta) throws Exception {
        Path destino = pasta.resolve("rampa anotada.mp4");
        var previa = AnaliseVideo.previa(arquivo);
        assertEquals(1920, previa.largura());
        assertEquals(1080, previa.altura());

        var progresso = new AtomicInteger();
        var resultado = AnaliseVideo.analisar(arquivo, modelo, RAMPA, previa.largura(), previa.altura(),
                () -> false, progresso::set);

        assertEquals(19, resultado.analisados());
        assertEquals(resultado.analisados(), progresso.get());
        assertTrue(resultado.sinalizados() > 0 && resultado.sinalizados() <= resultado.analisados());
        assertEquals(POSSIVEL_OBSTRUCAO, resultado.analiseExibida().estado());
        assertTrue(resultado.segundoExibido() >= 0 && resultado.segundoExibido() < resultado.analisados());
        assertEquals(previa.largura(), resultado.quadroExibido().largura());
        assertEquals(previa.altura(), resultado.quadroExibido().altura());
        assertFalse(Files.exists(destino));

        assertThrows(CancellationException.class, () -> ExportadorVideo.salvar(resultado, destino, () -> true));
        assertFalse(Files.exists(destino));

        ExportadorVideo.salvar(resultado, destino, () -> false);
        var quadroAnotado = AnaliseVideo.previa(destino);
        assertEquals(previa.largura(), quadroAnotado.largura());
        assertEquals(previa.altura(), quadroAnotado.altura());
        int borda = (RAMPA.y() * previa.largura() + RAMPA.x() + RAMPA.largura() / 2) * 4;
        byte[] pixels = quadroAnotado.pixelsBgra();
        assertTrue(Byte.toUnsignedInt(pixels[borda]) > 150 && Byte.toUnsignedInt(pixels[borda + 2]) < 100,
                "A borda azul da região monitorada deve aparecer no primeiro quadro exportado.");

        Path existente = Files.writeString(pasta.resolve("existente.mp4"), "conteúdo original");
        assertThrows(IOException.class, () -> ExportadorVideo.salvar(resultado, existente, () -> false));
        assertEquals("conteúdo original", Files.readString(existente));
        System.out.printf("Vídeo real | %s | %d quadros analisados | %d sinalizados | quadro exibido: %d s%n",
                resultado.analiseExibida().estado(), resultado.analisados(), resultado.sinalizados(), resultado.segundoExibido());
    }

    @Test
    void interrompeAAnaliseQuandoSolicitadoEntreAsAmostras() {
        var progresso = new AtomicInteger();

        assertThrows(CancellationException.class, () -> AnaliseVideo.analisar(arquivo, modelo, RAMPA, 1920, 1080,
                () -> progresso.get() > 0, progresso::set));
        assertEquals(1, progresso.get());
    }
}

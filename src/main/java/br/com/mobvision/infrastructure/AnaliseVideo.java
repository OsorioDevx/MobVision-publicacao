package br.com.mobvision.infrastructure;

import ai.onnxruntime.OrtException;
import br.com.mobvision.application.AnalisadorObstrucao;
import br.com.mobvision.application.ResultadoAnalise;
import br.com.mobvision.domain.CriteriosObstrucao;
import br.com.mobvision.domain.Retangulo;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

public final class AnaliseVideo {
    private AnaliseVideo() {
    }

    public static Quadro previa(Path arquivo) throws IOException, InterruptedException {
        try (var leitor = new LeitorVideo(arquivo, true); ImagemOpenCv quadro = leitor.ler()) {
            if (quadro == null) {
                throw new IOException("O vídeo não contém quadros para exibir.");
            }
            leitor.verificarConclusao();
            return Quadro.copiarDe(quadro);
        }
    }

    public static Resultado analisar(Path arquivo, Path modelo, Retangulo regiao, int largura, int altura,
                                    BooleanSupplier cancelado, IntConsumer progresso)
            throws IOException, InterruptedException {
        var criterios = CriteriosObstrucao.padrao();
        var analisador = new AnalisadorObstrucao(criterios);
        int analisados = 0;
        int sinalizados = 0;
        int segundoExibido = 0;
        Quadro quadroExibido = null;
        ResultadoAnalise analiseExibida = null;

        try (var leitor = new LeitorVideo(arquivo, false); var yolo = new Yolo11Detector(modelo)) {
            while (!cancelado.getAsBoolean()) {
                try (ImagemOpenCv quadro = leitor.ler()) {
                    if (quadro == null || cancelado.getAsBoolean()) {
                        break;
                    }
                    if (quadro.largura() != largura || quadro.altura() != altura) {
                        throw new IOException("As dimensões dos quadros não correspondem à prévia do vídeo.");
                    }
                    var resultado = analisador.analisar(largura, altura, regiao,
                            yolo.paraImagem(quadro, criterios.confiancaMinima()));
                    if (resultado.motivo().isPresent()) {
                        throw new IOException("Falha na amostra de %d s. ".formatted(analisados)
                                + resultado.motivo().orElseThrow());
                    }

                    boolean sinalizado = resultado.estado() == ResultadoAnalise.Estado.POSSIVEL_OBSTRUCAO;
                    if (analisados == 0 || (sinalizado && sinalizados == 0)) {
                        quadroExibido = Quadro.copiarDe(quadro);
                        analiseExibida = resultado;
                        segundoExibido = analisados;
                    }
                    if (sinalizado) {
                        sinalizados++;
                    }
                    progresso.accept(++analisados);
                }
            }
        } catch (OrtException falha) {
            throw new IOException("Não foi possível usar o modelo ONNX. " + falha.getMessage(), falha);
        }

        if (cancelado.getAsBoolean()) {
            throw new CancellationException("Análise de vídeo cancelada.");
        }
        if (analisados == 0) {
            throw new IOException("O vídeo não contém quadros para analisar.");
        }
        return new Resultado(analisados, sinalizados, segundoExibido, quadroExibido, analiseExibida);
    }

    public record Quadro(int largura, int altura, byte[] pixelsBgra) {
        static Quadro copiarDe(ImagemOpenCv quadro) {
            return new Quadro(quadro.largura(), quadro.altura(), quadro.copiarPixelsBgra());
        }
    }

    public record Resultado(int analisados, int sinalizados, int segundoExibido, Quadro quadroExibido,
                            ResultadoAnalise analiseExibida) {
    }
}

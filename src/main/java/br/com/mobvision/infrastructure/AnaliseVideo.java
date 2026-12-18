package br.com.mobvision.infrastructure;

import ai.onnxruntime.OrtException;
import br.com.mobvision.application.AnalisadorObstrucao;
import br.com.mobvision.application.ResultadoAnalise;
import br.com.mobvision.domain.CriteriosObstrucao;
import br.com.mobvision.domain.Retangulo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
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
        Origem origem = Origem.ler(arquivo);
        List<ResultadoAnalise> amostras = new ArrayList<>();
        int sinalizados = 0;
        int segundoExibido = 0;
        Quadro quadroExibido = null;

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
                        throw new IOException("Falha na amostra de %d s. ".formatted(amostras.size())
                                + resultado.motivo().orElseThrow());
                    }

                    boolean sinalizado = resultado.estado() == ResultadoAnalise.Estado.POSSIVEL_OBSTRUCAO;
                    if (amostras.isEmpty() || (sinalizado && sinalizados == 0)) {
                        quadroExibido = Quadro.copiarDe(quadro);
                        segundoExibido = amostras.size();
                    }
                    if (sinalizado) {
                        sinalizados++;
                    }
                    amostras.add(resultado);
                    progresso.accept(amostras.size());
                }
            }
        } catch (OrtException falha) {
            throw new IOException("Não foi possível usar o modelo ONNX. " + falha.getMessage(), falha);
        }

        if (cancelado.getAsBoolean()) {
            throw new CancellationException("Análise de vídeo cancelada.");
        }
        if (amostras.isEmpty()) {
            throw new IOException("O vídeo não contém quadros para analisar.");
        }
        origem.verificar();
        return new Resultado(origem, regiao, amostras, sinalizados, segundoExibido, quadroExibido);
    }

    public record Quadro(int largura, int altura, byte[] pixelsBgra) {
        static Quadro copiarDe(ImagemOpenCv quadro) {
            return new Quadro(quadro.largura(), quadro.altura(), quadro.copiarPixelsBgra());
        }
    }

    public record Origem(Path arquivo, long tamanho, FileTime modificacao, Object identificador) {
        static Origem ler(Path arquivo) throws IOException {
            Path absoluto = arquivo.toAbsolutePath();
            var atributos = Files.readAttributes(absoluto, BasicFileAttributes.class);
            return new Origem(absoluto, atributos.size(), atributos.lastModifiedTime(), atributos.fileKey());
        }

        void verificar() throws IOException {
            if (!equals(ler(arquivo))) {
                throw new IOException("O arquivo do vídeo mudou. Abra o vídeo novamente e repita a análise.");
            }
        }
    }

    public record Resultado(Origem origem, Retangulo regiao, List<ResultadoAnalise> amostras,
                            int sinalizados, int segundoExibido, Quadro quadroExibido) {
        public Resultado {
            amostras = List.copyOf(amostras);
        }

        public int analisados() {
            return amostras.size();
        }

        public ResultadoAnalise analiseExibida() {
            return amostras.get(segundoExibido);
        }
    }
}

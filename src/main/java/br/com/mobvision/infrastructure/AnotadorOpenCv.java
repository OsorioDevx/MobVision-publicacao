package br.com.mobvision.infrastructure;

import br.com.mobvision.application.ResultadoAnalise;
import br.com.mobvision.domain.Deteccao;
import br.com.mobvision.domain.Retangulo;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.core.Point;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class AnotadorOpenCv {
    private static final Scalar REGIAO = new Scalar(255, 230, 0);
    private static final Scalar OBSTRUCAO = new Scalar(0, 110, 255);
    private static final Scalar DETECCAO = new Scalar(235, 235, 235);
    private static final Scalar FUNDO_ROTULO = new Scalar(20, 20, 20);
    private static final int FONTE = Imgproc.FONT_HERSHEY_SIMPLEX;

    private AnotadorOpenCv() {
    }

    public static void salvar(ImagemOpenCv imagem, Retangulo regiao, ResultadoAnalise resultado, Path destino)
            throws IOException {
        String nome = destino.toString().toLowerCase(Locale.ROOT);
        String extensao;
        if (nome.endsWith(".png")) {
            extensao = ".png";
        } else if (nome.endsWith(".jpg") || nome.endsWith(".jpeg")) {
            extensao = ".jpg";
        } else {
            throw new IOException("Use .png, .jpg ou .jpeg para a imagem anotada.");
        }

        Mat anotada = imagem.pixels().clone();
        MatOfByte codificada = new MatOfByte();
        try {
            desenhar(anotada, regiao, resultado);
            if (!Imgcodecs.imencode(extensao, anotada, codificada)) {
                throw new IOException("Não foi possível codificar a imagem anotada.");
            }
            gravarNovoArquivo(destino, codificada.toArray());
        } finally {
            codificada.release();
            anotada.release();
        }
    }

    private static void desenhar(Mat imagem, Retangulo regiao, ResultadoAnalise resultado) {
        double escala = Math.clamp(Math.min(imagem.cols(), imagem.rows()) / 850.0, 0.45, 4.0);
        int linha = Math.max(1, (int) Math.round(escala * 2));
        Set<Deteccao> obstrucoes = resultado.obstrucoes().stream()
                .map(ResultadoAnalise.Obstrucao::deteccao).collect(Collectors.toSet());
        for (Deteccao deteccao : resultado.deteccoes()) {
            if (!obstrucoes.contains(deteccao)) {
                Retangulo caixa = deteccao.caixa();
                contorno(imagem, caixa, DETECCAO, linha);
                rotulo(imagem, nomeComConfianca(deteccao), caixa.x(), caixa.y() - linha, escala);
            }
        }

        for (ResultadoAnalise.Obstrucao obstrucao : resultado.obstrucoes()) {
            Deteccao deteccao = obstrucao.deteccao();
            Retangulo caixa = deteccao.caixa();
            contorno(imagem, caixa, OBSTRUCAO, linha * 2);
            String texto = "Possivel obstrucao - " + nomeComConfianca(deteccao)
                    + String.format(Locale.ROOT, " / cobertura %.1f%%", obstrucao.cobertura() * 100);
            rotulo(imagem, texto, caixa.x(), caixa.y() - linha, escala);
        }

        contorno(imagem, regiao, REGIAO, linha);
        rotulo(imagem, "Regiao monitorada", regiao.x(), regiao.y() + regiao.altura() - linha, escala);
    }

    private static String nomeComConfianca(Deteccao deteccao) {
        return String.format(Locale.ROOT, "%s %.1f%%", deteccao.categoria(), deteccao.confianca() * 100);
    }

    private static void contorno(Mat imagem, Retangulo caixa, Scalar cor, int linha) {
        Point inicio = new Point(caixa.x(), caixa.y());
        Point fim = new Point(caixa.x() + caixa.largura() - 1, caixa.y() + caixa.altura() - 1);
        Imgproc.rectangle(imagem, inicio, fim, cor, linha);
    }

    private static void rotulo(Mat imagem, String texto, int xDesejado, int yDesejado, double escala) {
        int espessura = Math.max(1, (int) Math.round(escala));
        int margem = 2 * espessura;
        int[] base = new int[1];
        Size tamanho = Imgproc.getTextSize(texto, FONTE, escala, espessura, base);
        int x = Math.clamp(xDesejado, 0, Math.max(0, imagem.cols() - (int) tamanho.width - 2 * margem));
        int yMaximo = Math.max(0, imagem.rows() - base[0] - margem - 1);
        int y = Math.clamp(yDesejado, Math.min(yMaximo, (int) tamanho.height + margem), yMaximo);
        Imgproc.rectangle(imagem, new Point(x, y - tamanho.height - margem),
                new Point(x + tamanho.width + 2 * margem, y + base[0] + margem), FUNDO_ROTULO, Imgproc.FILLED);
        Imgproc.putText(imagem, texto, new Point(x + margem, y), FONTE, escala, DETECCAO, espessura, Imgproc.LINE_AA);
    }

    private static void gravarNovoArquivo(Path destino, byte[] dados) throws IOException {
        Files.createDirectories(destino.toAbsolutePath().getParent());
        OutputStream arquivo;
        try {
            arquivo = Files.newOutputStream(destino, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (FileAlreadyExistsException falha) {
            throw new IOException("O arquivo de saída já existe. Escolha outro caminho: " + destino, falha);
        }
        try (arquivo) {
            arquivo.write(dados);
        } catch (IOException falha) {
            try {
                Files.deleteIfExists(destino);
            } catch (IOException falhaAoLimpar) {
                falha.addSuppressed(falhaAoLimpar);
            }
            throw falha;
        }
    }
}

package br.com.mobvision.infrastructure;

import nu.pattern.OpenCV;
import org.opencv.core.Mat;
import org.opencv.imgcodecs.Imgcodecs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ImagemOpenCv implements AutoCloseable {
    private final Mat pixels;

    private ImagemOpenCv(Mat pixels) {
        this.pixels = pixels;
    }

    public static ImagemOpenCv abrir(Path arquivo) throws IOException {
        if (!Files.isRegularFile(arquivo) || !Files.isReadable(arquivo)) {
            throw new IOException("Imagem indisponível para leitura: " + arquivo);
        }

        OpenCV.loadLocally();
        Mat pixels = Imgcodecs.imread(arquivo.toString(), Imgcodecs.IMREAD_COLOR);
        if (pixels.empty()) {
            pixels.release();
            throw new IOException("Não foi possível decodificar a imagem: " + arquivo);
        }
        return new ImagemOpenCv(pixels);
    }

    public int largura() {
        return pixels.cols();
    }

    public int altura() {
        return pixels.rows();
    }

    Mat pixels() {
        return pixels;
    }

    @Override
    public void close() {
        pixels.release();
    }
}

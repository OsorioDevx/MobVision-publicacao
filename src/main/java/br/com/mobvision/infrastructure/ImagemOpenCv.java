package br.com.mobvision.infrastructure;

import nu.pattern.OpenCV;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;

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

    static ImagemOpenCv decodificarQuadro(byte[] bmp) throws IOException {
        OpenCV.loadLocally();
        MatOfByte codificado = new MatOfByte(bmp);
        try {
            Mat pixels = Imgcodecs.imdecode(codificado, Imgcodecs.IMREAD_COLOR);
            if (pixels.empty()) {
                pixels.release();
                throw new IOException("Não foi possível decodificar um quadro do vídeo.");
            }
            return new ImagemOpenCv(pixels);
        } finally {
            codificado.release();
        }
    }

    public int altura() {
        return pixels.rows();
    }

    public ImagemOpenCv copiar() {
        return new ImagemOpenCv(pixels.clone());
    }

    public byte[] copiarPixelsBgra() {
        byte[] dados = new byte[Math.multiplyExact(Math.multiplyExact(largura(), altura()), 4)];
        Mat bgra = new Mat();
        try {
            Imgproc.cvtColor(pixels, bgra, Imgproc.COLOR_BGR2BGRA);
            bgra.get(0, 0, dados);
            return dados;
        } finally {
            bgra.release();
        }
    }

    Mat pixels() {
        return pixels;
    }

    @Override
    public void close() {
        pixels.release();
    }
}

package br.com.mobvision.infrastructure;

import ai.onnxruntime.NodeInfo;
import ai.onnxruntime.OnnxJavaType;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import ai.onnxruntime.TensorInfo;
import br.com.mobvision.application.DetectorDeObjetos;
import br.com.mobvision.domain.Deteccao;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.dnn.Dnn;
import org.opencv.imgproc.Imgproc;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;

public final class Yolo11Detector implements AutoCloseable {
    private static final int TAMANHO_ENTRADA = 640;
    private static final long[] FORMA_ENTRADA = {1, 3, TAMANHO_ENTRADA, TAMANHO_ENTRADA};
    private static final long[] FORMA_SAIDA = {1, 4 + PosProcessamentoYolo11.CATEGORIAS.size(), 8400};

    private final OrtEnvironment ambiente;
    private final OrtSession sessao;
    private final String nomeEntrada;

    public Yolo11Detector(Path modelo) throws IOException, OrtException {
        if (!Files.isRegularFile(modelo) || !Files.isReadable(modelo)) {
            throw new IOException("Modelo ONNX indisponível para leitura: " + modelo);
        }

        ambiente = OrtEnvironment.getEnvironment();
        try (OrtSession.SessionOptions opcoes = new OrtSession.SessionOptions()) {
            opcoes.addCPU(true);
            sessao = ambiente.createSession(modelo.toString(), opcoes);
        }

        try {
            nomeEntrada = validarTensor(sessao.getInputInfo(), FORMA_ENTRADA, "entrada");
            validarTensor(sessao.getOutputInfo(), FORMA_SAIDA, "saída");
            validarCategorias();
        } catch (IOException | OrtException | RuntimeException falha) {
            try {
                sessao.close();
            } catch (OrtException falhaAoFechar) {
                falha.addSuppressed(falhaAoFechar);
            }
            throw falha;
        }
    }

    public static List<String> categoriasDisponiveis() {
        return PosProcessamentoYolo11.CATEGORIAS;
    }

    public DetectorDeObjetos paraImagem(ImagemOpenCv imagem, double confiancaMinima) {
        Objects.requireNonNull(imagem);
        if (!(confiancaMinima >= 0 && confiancaMinima <= 1)) {
            throw new IllegalArgumentException("A confiança mínima deve estar entre 0 e 1.");
        }
        return () -> detectar(imagem, confiancaMinima);
    }

    private List<Deteccao> detectar(ImagemOpenCv imagem, double confiancaMinima)
            throws DetectorDeObjetos.FalhaDeteccao {
        if (imagem.pixels().empty()) {
            throw new DetectorDeObjetos.FalhaDeteccao("A imagem foi fechada antes da inferência.", null);
        }

        Letterbox ajuste = Letterbox.ajustar(imagem.largura(), imagem.altura(), TAMANHO_ENTRADA);
        float[] pixels = prepararEntrada(imagem.pixels(), ajuste);
        try (OnnxTensor entrada = OnnxTensor.createTensor(ambiente, FloatBuffer.wrap(pixels), FORMA_ENTRADA);
             OrtSession.Result resultado = sessao.run(Map.of(nomeEntrada, entrada))) {
            float[][][] saida = (float[][][]) resultado.get(0).getValue();
            return PosProcessamentoYolo11.interpretar(saida[0], ajuste, confiancaMinima);
        } catch (OrtException falha) {
            throw new DetectorDeObjetos.FalhaDeteccao("Falha na inferência do YOLO11n. " + falha.getMessage(), falha);
        }
    }

    private static float[] prepararEntrada(Mat original, Letterbox ajuste) {
        Mat redimensionada = new Mat();
        Mat comMargens = new Mat();
        try {
            Size tamanhoAjustado = new Size(ajuste.larguraAjustada(), ajuste.alturaAjustada());
            Imgproc.resize(original, redimensionada, tamanhoAjustado, 0, 0, Imgproc.INTER_LINEAR);
            int margemInferior = TAMANHO_ENTRADA - ajuste.alturaAjustada() - ajuste.margemSuperior();
            int margemDireita = TAMANHO_ENTRADA - ajuste.larguraAjustada() - ajuste.margemEsquerda();
            Core.copyMakeBorder(redimensionada, comMargens, ajuste.margemSuperior(), margemInferior,
                    ajuste.margemEsquerda(), margemDireita, Core.BORDER_CONSTANT, new Scalar(114, 114, 114));

            Size tamanhoEntrada = new Size(TAMANHO_ENTRADA, TAMANHO_ENTRADA);
            Mat blobRgb = Dnn.blobFromImage(comMargens, 1.0 / 255, tamanhoEntrada, new Scalar(0),
                    true, false, CvType.CV_32F);
            try {
                float[] pixels = new float[3 * TAMANHO_ENTRADA * TAMANHO_ENTRADA];
                blobRgb.get(new int[]{0, 0, 0, 0}, pixels);
                return pixels;
            } finally {
                blobRgb.release();
            }
        } finally {
            comMargens.release();
            redimensionada.release();
        }
    }

    private static String validarTensor(Map<String, NodeInfo> tensores, long[] forma, String papel) throws IOException {
        if (tensores.size() == 1) {
            NodeInfo no = tensores.values().iterator().next();
            if (no.getInfo() instanceof TensorInfo tensor
                    && tensor.type == OnnxJavaType.FLOAT && Arrays.equals(tensor.getShape(), forma)) {
                return no.getName();
            }
        }
        throw new IOException("O modelo precisa ter um tensor de " + papel + " FP32 com forma "
                + Arrays.toString(forma) + ".");
    }

    private void validarCategorias() throws OrtException, IOException {
        StringJoiner categoriasEsperadas = new StringJoiner(", ", "{", "}");
        for (int i = 0; i < PosProcessamentoYolo11.CATEGORIAS.size(); i++) {
            categoriasEsperadas.add(i + ": '" + PosProcessamentoYolo11.CATEGORIAS.get(i) + "'");
        }
        String nomesDoModelo = sessao.getMetadata().getCustomMetadataValue("names").orElse("");
        if (!nomesDoModelo.equals(categoriasEsperadas.toString())) {
            throw new IOException("O modelo precisa ter as categorias COCO na ordem da exportação do YOLO11n.");
        }
    }

    @Override
    public void close() throws OrtException {
        sessao.close();
    }
}

package br.com.mobvision.infrastructure;

import ai.onnxruntime.OrtException;
import br.com.mobvision.application.AnalisadorObstrucao;
import br.com.mobvision.application.DetectorDeObjetos;
import br.com.mobvision.application.ResultadoAnalise;
import br.com.mobvision.domain.CriteriosObstrucao;
import br.com.mobvision.domain.Deteccao;
import br.com.mobvision.domain.Retangulo;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public final class AnaliseComYolo {
    public static final Path MODELO_PADRAO = Path.of("models/yolo11n.onnx");

    private AnaliseComYolo() {
    }

    public static ResultadoAnalise analisar(ImagemOpenCv imagem, Retangulo regiao, Path modelo,
                                           CriteriosObstrucao criterios) {
        var analisador = new AnalisadorObstrucao(criterios);
        return analisador.analisar(imagem.largura(), imagem.altura(), regiao,
                () -> detectar(imagem, modelo, criterios.confiancaMinima()));
    }

    private static List<Deteccao> detectar(ImagemOpenCv imagem, Path modelo, double confiancaMinima)
            throws DetectorDeObjetos.FalhaDeteccao {
        try (var yolo = new Yolo11Detector(modelo)) {
            return yolo.paraImagem(imagem, confiancaMinima).detectar();
        } catch (IOException | OrtException | LinkageError falha) {
            String detalhe = falha.getMessage();
            if (detalhe == null || detalhe.isBlank()) {
                detalhe = falha.getClass().getSimpleName();
            }
            throw new DetectorDeObjetos.FalhaDeteccao("Problema no modelo ONNX. " + detalhe, falha);
        }
    }
}

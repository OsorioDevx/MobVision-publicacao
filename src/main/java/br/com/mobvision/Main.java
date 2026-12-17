package br.com.mobvision;

import ai.onnxruntime.OrtException;
import br.com.mobvision.application.AnalisadorObstrucao;
import br.com.mobvision.application.DetectorDeObjetos;
import br.com.mobvision.application.ResultadoAnalise;
import br.com.mobvision.domain.Deteccao;
import br.com.mobvision.domain.Retangulo;
import br.com.mobvision.infrastructure.AnotadorOpenCv;
import br.com.mobvision.infrastructure.ImagemOpenCv;
import br.com.mobvision.infrastructure.Yolo11Detector;

import java.io.IOException;
import java.io.PrintStream;
import java.util.List;
import java.util.Locale;

public final class Main {
    private static final int ANALISE_INDETERMINADA = 2;
    private static final int FALHA_NA_SAIDA = 3;
    private static final Locale PORTUGUES = Locale.forLanguageTag("pt-BR");
    private static final String AJUDA = """
            MobVision · Análise de acessibilidade urbana

            Uso: java -jar target/mobvision-0.1.0-SNAPSHOT.jar --imagem FOTO --regiao X,Y,LARGURA,ALTURA [opções]

              --imagem CAMINHO       Imagem de entrada, por exemplo JPEG ou PNG
              --regiao X,Y,L,A       Retângulo em pixels. A origem fica no canto superior esquerdo
              --modelo CAMINHO       Modelo ONNX (padrão: models/yolo11n.onnx)
              --saida CAMINHO        Gera uma cópia anotada em PNG ou JPEG
              --confianca VALOR      Confiança mínima de 0 a 1 (padrão: 0.50)
              --cobertura VALOR      Cobertura mínima de 0 a 1 (padrão: 0.20)
              --categorias LISTA     Classes COCO em inglês, separadas por vírgula
              --ajuda, -h            Mostra esta ajuda
            """;

    private Main() {
    }

    public static void main(String[] args) {
        int codigo = executar(args, System.out, System.err);
        if (codigo != 0) {
            System.exit(codigo);
        }
    }

    static int executar(String[] args, PrintStream saida, PrintStream erros) {
        if (args.length == 1 && (args[0].equals("--ajuda") || args[0].equals("-h"))) {
            saida.print(AJUDA);
            return 0;
        }

        OpcoesTerminal opcoes;
        try {
            opcoes = OpcoesTerminal.ler(args);
        } catch (IllegalArgumentException falha) {
            int codigo = indeterminado(erros, falha.getMessage());
            erros.println("Use --ajuda para ver as opções do comando.");
            return codigo;
        }

        try (ImagemOpenCv imagem = ImagemOpenCv.abrir(opcoes.imagem())) {
            var analisador = new AnalisadorObstrucao(opcoes.criterios());
            ResultadoAnalise resultado = analisador.analisar(imagem.largura(), imagem.altura(), opcoes.regiao(),
                    () -> detectar(imagem, opcoes));
            if (resultado.motivo().isPresent()) {
                return indeterminado(erros, resultado.motivo().orElseThrow());
            }

            imprimirAnalise(saida, imagem, opcoes.regiao(), resultado);
            if (opcoes.saida() != null) {
                try {
                    AnotadorOpenCv.salvar(imagem, opcoes.regiao(), resultado, opcoes.saida());
                    saida.println("Imagem anotada: " + opcoes.saida());
                } catch (IOException | RuntimeException | LinkageError falha) {
                    erros.println("Falha ao salvar a imagem anotada. " + detalhe(falha));
                    return FALHA_NA_SAIDA;
                }
            }
            return 0;
        } catch (IOException | RuntimeException | LinkageError falha) {
            return indeterminado(erros, detalhe(falha));
        }
    }

    private static List<Deteccao> detectar(ImagemOpenCv imagem, OpcoesTerminal opcoes)
            throws DetectorDeObjetos.FalhaDeteccao {
        try (var yolo = new Yolo11Detector(opcoes.modelo())) {
            return yolo.paraImagem(imagem, opcoes.criterios().confiancaMinima()).detectar();
        } catch (IOException | OrtException | LinkageError falha) {
            throw new DetectorDeObjetos.FalhaDeteccao("Problema no modelo ONNX. " + detalhe(falha), falha);
        }
    }

    private static void imprimirAnalise(PrintStream saida, ImagemOpenCv imagem, Retangulo regiao,
                                       ResultadoAnalise resultado) {
        saida.println("MobVision · Análise de acessibilidade urbana");
        saida.printf("Imagem: %d × %d px%n", imagem.largura(), imagem.altura());
        saida.printf("Região monitorada: x=%d, y=%d, largura=%d, altura=%d px%n",
                regiao.x(), regiao.y(), regiao.largura(), regiao.altura());
        saida.println("Detecções consideradas pelo detector: " + resultado.deteccoes().size());
        for (ResultadoAnalise.Obstrucao obstrucao : resultado.obstrucoes()) {
            Deteccao deteccao = obstrucao.deteccao();
            saida.printf(PORTUGUES, "Objeto sinalizado: %s | confiança %.2f%% | cobertura %.2f%%%n",
                    nomeParaTerminal(deteccao.categoria()), deteccao.confianca() * 100, obstrucao.cobertura() * 100);
        }
        saida.println("Resultado: " + resultado.estado());
        if (resultado.estado() == ResultadoAnalise.Estado.POSSIVEL_OBSTRUCAO) {
            saida.println("Revise a região na imagem. A sobreposição na foto indica uma possível obstrução.");
        } else {
            saida.println("A análise da foto não identificou uma possível obstrução.");
        }
    }

    private static String nomeParaTerminal(String categoria) {
        return switch (categoria) {
            case "car" -> "carro";
            case "motorcycle" -> "motocicleta";
            case "truck" -> "caminhão";
            case "bus" -> "ônibus";
            case "bicycle" -> "bicicleta";
            case "person" -> "pessoa";
            default -> categoria;
        };
    }

    private static int indeterminado(PrintStream erros, String motivo) {
        erros.println("Resultado: INDETERMINADO");
        erros.println("Motivo: " + motivo);
        return ANALISE_INDETERMINADA;
    }

    private static String detalhe(Throwable falha) {
        String mensagem = falha.getMessage();
        return mensagem == null || mensagem.isBlank() ? falha.getClass().getSimpleName() : mensagem;
    }
}

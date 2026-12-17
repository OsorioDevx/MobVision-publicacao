package br.com.mobvision.infrastructure;

import br.com.mobvision.domain.Deteccao;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class PosProcessamentoYolo11 {
    static final List<String> CATEGORIAS = List.of(
            "person", "bicycle", "car", "motorcycle", "airplane", "bus", "train", "truck", "boat",
            "traffic light", "fire hydrant", "stop sign", "parking meter", "bench", "bird", "cat", "dog",
            "horse", "sheep", "cow", "elephant", "bear", "zebra", "giraffe", "backpack", "umbrella",
            "handbag", "tie", "suitcase", "frisbee", "skis", "snowboard", "sports ball", "kite",
            "baseball bat", "baseball glove", "skateboard", "surfboard", "tennis racket", "bottle",
            "wine glass", "cup", "fork", "knife", "spoon", "bowl", "banana", "apple", "sandwich",
            "orange", "broccoli", "carrot", "hot dog", "pizza", "donut", "cake", "chair", "couch",
            "potted plant", "bed", "dining table", "toilet", "tv", "laptop", "mouse", "remote",
            "keyboard", "cell phone", "microwave", "oven", "toaster", "sink", "refrigerator", "book",
            "clock", "vase", "scissors", "teddy bear", "hair drier", "toothbrush");
    private static final int CANAIS_CAIXA = 4;
    private static final double LIMITE_IOU_NMS = 0.45;

    private PosProcessamentoYolo11() {
    }

    static List<Deteccao> interpretar(float[][] saida, Letterbox ajuste, double confiancaMinima) {
        List<CaixaPrevista> caixas = new ArrayList<>();
        for (int indice = 0; indice < saida[0].length; indice++) {
            int melhorClasse = 0;
            for (int classe = 1; classe < CATEGORIAS.size(); classe++) {
                if (saida[CANAIS_CAIXA + classe][indice] > saida[CANAIS_CAIXA + melhorClasse][indice]) {
                    melhorClasse = classe;
                }
            }

            float confianca = saida[CANAIS_CAIXA + melhorClasse][indice];
            if (!(confianca >= 0 && confianca <= 1)) {
                throw new IllegalArgumentException("O YOLO retornou uma confiança inválida.");
            }
            if (confianca >= confiancaMinima) {
                double centroX = saida[0][indice];
                double centroY = saida[1][indice];
                double largura = saida[2][indice];
                double altura = saida[3][indice];
                if (!Double.isFinite(centroX) || !Double.isFinite(centroY)
                        || !Double.isFinite(largura) || !Double.isFinite(altura)) {
                    throw new IllegalArgumentException("O YOLO retornou coordenadas inválidas.");
                }
                if (largura > 0 && altura > 0) {
                    caixas.add(new CaixaPrevista(melhorClasse, confianca,
                            centroX - largura / 2, centroY - altura / 2,
                            centroX + largura / 2, centroY + altura / 2));
                }
            }
        }

        caixas.sort(Comparator.comparingDouble(CaixaPrevista::confianca).reversed());
        Map<Integer, List<CaixaPrevista>> aceitasPorClasse = new HashMap<>();
        List<Deteccao> deteccoes = new ArrayList<>();
        for (CaixaPrevista caixa : caixas) {
            List<CaixaPrevista> aceitas = aceitasPorClasse.computeIfAbsent(caixa.classe(), classe -> new ArrayList<>());
            if (aceitas.stream().anyMatch(aceita -> caixa.iou(aceita) > LIMITE_IOU_NMS)) {
                continue;
            }
            ajuste.caixaNaImagemOriginal(caixa.esquerda(), caixa.topo(), caixa.direita(), caixa.base())
                    .ifPresent(retangulo -> {
                        aceitas.add(caixa);
                        deteccoes.add(new Deteccao(CATEGORIAS.get(caixa.classe()), caixa.confianca(), retangulo));
                    });
        }
        return List.copyOf(deteccoes);
    }

    private record CaixaPrevista(int classe, double confianca, double esquerda, double topo,
                                 double direita, double base) {
        double iou(CaixaPrevista outra) {
            double largura = Math.max(0, Math.min(direita, outra.direita) - Math.max(esquerda, outra.esquerda));
            double altura = Math.max(0, Math.min(base, outra.base) - Math.max(topo, outra.topo));
            double intersecao = largura * altura;
            return intersecao / (area() + outra.area() - intersecao);
        }

        private double area() {
            return (direita - esquerda) * (base - topo);
        }
    }
}

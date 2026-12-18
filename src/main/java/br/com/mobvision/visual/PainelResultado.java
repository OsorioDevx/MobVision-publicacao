package br.com.mobvision.visual;

import br.com.mobvision.application.ResultadoAnalise;
import br.com.mobvision.domain.Deteccao;
import br.com.mobvision.infrastructure.AnaliseVideo;
import javafx.css.PseudoClass;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.Locale;
import java.util.TreeMap;
import java.util.stream.Collectors;

final class PainelResultado extends VBox {
    private static final PseudoClass ATENCAO = PseudoClass.getPseudoClass("atencao");
    private static final Locale PORTUGUES = Locale.forLanguageTag("pt-BR");
    private final Label estado = new Label();
    private final Label detalhes = new Label();

    PainelResultado() {
        setSpacing(6);
        getStyleClass().add("resultado-analise");
        estado.getStyleClass().add("estado-analise");
        estado.setWrapText(true);
        detalhes.setWrapText(true);
        getChildren().addAll(estado, detalhes);
        managedProperty().bind(visibleProperty());
        setVisible(false);
    }

    void mostrar(ResultadoAnalise resultado) {
        if (resultado.motivo().isPresent()) {
            mostrarFalha(resultado.motivo().orElseThrow());
            return;
        }

        mostrarEstado(resultado.estado(), descreverQuadro(resultado));
    }

    void mostrarVideo(AnaliseVideo.Resultado video) {
        var quadro = video.analiseExibida();
        String resumo = "Quadros analisados: %d%nQuadros sinalizados: %d%nQuadro exibido: %d s%n"
                .formatted(video.analisados(), video.sinalizados(), video.segundoExibido());
        mostrarEstado(quadro.estado(), resumo + descreverQuadro(quadro));
    }

    private static String descreverQuadro(ResultadoAnalise resultado) {
        var categorias = resultado.deteccoes().stream().collect(
                Collectors.groupingBy(Deteccao::categoria, TreeMap::new, Collectors.counting()));
        StringBuilder texto = new StringBuilder("Detecções: ").append(resultado.deteccoes().size());
        if (!categorias.isEmpty()) {
            String classes = categorias.entrySet().stream()
                    .map(entrada -> entrada.getKey() + " (" + entrada.getValue() + ")")
                    .collect(Collectors.joining(", "));
            texto.append('\n').append(classes);
        }
        for (ResultadoAnalise.Obstrucao obstrucao : resultado.obstrucoes()) {
            texto.append(String.format(PORTUGUES, "%n%s · confiança %.2f%% · cobertura %.2f%%",
                    obstrucao.deteccao().categoria(), obstrucao.deteccao().confianca() * 100, obstrucao.cobertura() * 100));
        }
        if (resultado.obstrucoes().isEmpty()) {
            texto.append("\nNenhuma possível obstrução identificada no quadro.");
        }
        return texto.toString();
    }

    void mostrarFalha(String motivo) {
        mostrarEstado(ResultadoAnalise.Estado.INDETERMINADO, motivo);
    }

    private void mostrarEstado(ResultadoAnalise.Estado resultado, String texto) {
        estado.setText(resultado.toString());
        detalhes.setText(texto);
        pseudoClassStateChanged(ATENCAO, resultado != ResultadoAnalise.Estado.LIVRE);
        setVisible(true);
    }
}

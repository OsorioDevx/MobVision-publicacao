package br.com.mobvision.application;

import br.com.mobvision.domain.Deteccao;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record ResultadoAnalise(List<Deteccao> deteccoes, List<Obstrucao> obstrucoes, Optional<String> motivo) {
    public ResultadoAnalise {
        deteccoes = List.copyOf(deteccoes);
        obstrucoes = List.copyOf(obstrucoes);
        Objects.requireNonNull(motivo);
        if (motivo.isPresent() && (!deteccoes.isEmpty() || !obstrucoes.isEmpty())) {
            throw new IllegalArgumentException("Uma análise indeterminada não pode apresentar detecções.");
        }
    }

    static ResultadoAnalise indeterminado(String motivo) {
        return new ResultadoAnalise(List.of(), List.of(), Optional.of(motivo));
    }

    public Estado estado() {
        if (motivo.isPresent()) {
            return Estado.INDETERMINADO;
        }
        return obstrucoes.isEmpty() ? Estado.LIVRE : Estado.POSSIVEL_OBSTRUCAO;
    }

    public enum Estado {
        LIVRE,
        POSSIVEL_OBSTRUCAO,
        INDETERMINADO
    }

    public record Obstrucao(Deteccao deteccao, double cobertura) {
    }
}

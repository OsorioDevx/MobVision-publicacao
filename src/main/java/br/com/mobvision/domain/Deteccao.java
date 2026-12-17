package br.com.mobvision.domain;

import java.util.Objects;

public record Deteccao(String categoria, double confianca, Retangulo caixa) {
    public Deteccao {
        if (categoria == null || categoria.isBlank()) {
            throw new IllegalArgumentException("A categoria da detecção deve ser informada.");
        }
        if (!(confianca >= 0 && confianca <= 1)) {
            throw new IllegalArgumentException("A confiança da detecção deve estar entre 0 e 1.");
        }
        Objects.requireNonNull(caixa, "A caixa delimitadora da detecção deve ser informada.");
    }
}

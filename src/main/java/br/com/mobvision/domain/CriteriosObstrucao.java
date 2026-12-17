package br.com.mobvision.domain;

import java.util.Set;

public record CriteriosObstrucao(double confiancaMinima, double coberturaMinima,
                                Set<String> categoriasRelevantes) {
    public CriteriosObstrucao {
        if (!(confiancaMinima >= 0 && confiancaMinima <= 1)) {
            throw new IllegalArgumentException("A confiança mínima deve estar entre 0 e 1.");
        }
        if (!(coberturaMinima >= 0 && coberturaMinima <= 1)) {
            throw new IllegalArgumentException("A cobertura mínima deve estar entre 0 e 1.");
        }
        categoriasRelevantes = Set.copyOf(categoriasRelevantes);
        if (categoriasRelevantes.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("As categorias relevantes devem ter nomes preenchidos.");
        }
    }

    public static CriteriosObstrucao padrao() {
        return new CriteriosObstrucao(0.50, 0.20, Set.of("car", "motorcycle", "truck", "bus", "bicycle"));
    }
}

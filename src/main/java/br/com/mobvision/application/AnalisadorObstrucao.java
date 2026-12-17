package br.com.mobvision.application;

import br.com.mobvision.domain.CriteriosObstrucao;
import br.com.mobvision.domain.Deteccao;
import br.com.mobvision.domain.Retangulo;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class AnalisadorObstrucao {
    private final CriteriosObstrucao criterios;

    public AnalisadorObstrucao(CriteriosObstrucao criterios) {
        this.criterios = Objects.requireNonNull(criterios);
    }

    public ResultadoAnalise analisar(int larguraImagem, int alturaImagem, Retangulo regiao,
                                     DetectorDeObjetos detector) {
        if (larguraImagem <= 0 || alturaImagem <= 0) {
            return ResultadoAnalise.indeterminado("As dimensões da imagem devem ser positivas.");
        }
        if (regiao == null || !regiao.cabeNaImagem(larguraImagem, alturaImagem)) {
            return ResultadoAnalise.indeterminado("A região monitorada deve estar dentro da imagem.");
        }
        Objects.requireNonNull(detector, "O detector deve ser informado.");

        List<Deteccao> deteccoes;
        try {
            deteccoes = List.copyOf(detector.detectar());
        } catch (DetectorDeObjetos.FalhaDeteccao | RuntimeException falha) {
            String detalhe = falha.getMessage();
            String motivo = "Falha ao obter as detecções.";
            if (detalhe != null && !detalhe.isBlank()) {
                motivo += " " + detalhe;
            }
            return ResultadoAnalise.indeterminado(motivo);
        }

        List<ResultadoAnalise.Obstrucao> obstrucoes = new ArrayList<>();
        for (Deteccao deteccao : deteccoes) {
            if (!criterios.categoriasRelevantes().contains(deteccao.categoria())
                    || deteccao.confianca() < criterios.confiancaMinima()) {
                continue;
            }

            double cobertura = regiao.fracaoCobertaPor(deteccao.caixa());
            if (cobertura > 0 && cobertura >= criterios.coberturaMinima()) {
                obstrucoes.add(new ResultadoAnalise.Obstrucao(deteccao, cobertura));
            }
        }
        return new ResultadoAnalise(deteccoes, obstrucoes, Optional.empty());
    }
}

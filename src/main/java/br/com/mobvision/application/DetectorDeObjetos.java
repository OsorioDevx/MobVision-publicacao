package br.com.mobvision.application;

import br.com.mobvision.domain.Deteccao;

import java.util.List;

@FunctionalInterface
public interface DetectorDeObjetos {
    /** Retorna as detecções da imagem em análise, nas coordenadas originais. */
    List<Deteccao> detectar() throws FalhaDeteccao;

    class FalhaDeteccao extends Exception {
        public FalhaDeteccao(String mensagem, Throwable causa) {
            super(mensagem, causa);
        }
    }
}

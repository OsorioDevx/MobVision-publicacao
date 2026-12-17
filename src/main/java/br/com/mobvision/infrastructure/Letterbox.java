package br.com.mobvision.infrastructure;

import br.com.mobvision.domain.Retangulo;

import java.util.Optional;

record Letterbox(int larguraOriginal, int alturaOriginal, int larguraAjustada, int alturaAjustada,
                 int margemEsquerda, int margemSuperior) {
    static Letterbox ajustar(int largura, int altura, int tamanho) {
        double escala = (double) tamanho / Math.max(largura, altura);
        int larguraAjustada = Math.max(1, (int) Math.round(largura * escala));
        int alturaAjustada = Math.max(1, (int) Math.round(altura * escala));
        return new Letterbox(largura, altura, larguraAjustada, alturaAjustada,
                (tamanho - larguraAjustada) / 2, (tamanho - alturaAjustada) / 2);
    }

    Optional<Retangulo> caixaNaImagemOriginal(double x1, double y1, double x2, double y2) {
        double esquerda = Math.clamp((x1 - margemEsquerda) * larguraOriginal / larguraAjustada, 0, larguraOriginal);
        double topo = Math.clamp((y1 - margemSuperior) * alturaOriginal / alturaAjustada, 0, alturaOriginal);
        double direita = Math.clamp((x2 - margemEsquerda) * larguraOriginal / larguraAjustada, 0, larguraOriginal);
        double base = Math.clamp((y2 - margemSuperior) * alturaOriginal / alturaAjustada, 0, alturaOriginal);
        if (direita <= esquerda || base <= topo) {
            return Optional.empty();
        }

        int x = (int) Math.floor(esquerda);
        int y = (int) Math.floor(topo);
        return Optional.of(new Retangulo(x, y, (int) Math.ceil(direita) - x, (int) Math.ceil(base) - y));
    }
}

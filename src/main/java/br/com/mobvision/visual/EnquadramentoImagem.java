package br.com.mobvision.visual;

import br.com.mobvision.domain.Retangulo;

import java.util.Optional;

record EnquadramentoImagem(int largura, int altura, double escala, double esquerda, double topo) {
    static EnquadramentoImagem centralizar(int largura, int altura, double larguraPainel, double alturaPainel) {
        double escala = Math.min(larguraPainel / largura, alturaPainel / altura);
        return new EnquadramentoImagem(largura, altura, escala,
                (larguraPainel - largura * escala) / 2, (alturaPainel - altura * escala) / 2);
    }

    boolean contem(double xPainel, double yPainel) {
        return xPainel >= esquerda && xPainel <= esquerda + largura * escala
                && yPainel >= topo && yPainel <= topo + altura * escala;
    }

    Optional<Retangulo> regiao(double inicioX, double inicioY, double fimX, double fimY) {
        double x1 = Math.clamp((Math.min(inicioX, fimX) - esquerda) / escala, 0, largura);
        double y1 = Math.clamp((Math.min(inicioY, fimY) - topo) / escala, 0, altura);
        double x2 = Math.clamp((Math.max(inicioX, fimX) - esquerda) / escala, 0, largura);
        double y2 = Math.clamp((Math.max(inicioY, fimY) - topo) / escala, 0, altura);
        if (x1 >= x2 || y1 >= y2) {
            return Optional.empty();
        }

        int x = (int) Math.floor(x1);
        int y = (int) Math.floor(y1);
        return Optional.of(new Retangulo(x, y, (int) Math.ceil(x2) - x, (int) Math.ceil(y2) - y));
    }
}

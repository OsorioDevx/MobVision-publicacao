package br.com.mobvision.domain;

public record Retangulo(int x, int y, int largura, int altura) {
    public Retangulo {
        if (largura <= 0 || altura <= 0) {
            throw new IllegalArgumentException("A largura e a altura do retângulo devem ser positivas.");
        }
    }

    public boolean cabeNaImagem(int larguraImagem, int alturaImagem) {
        return x >= 0 && y >= 0 && direita() <= larguraImagem && base() <= alturaImagem;
    }

    public long areaIntersecao(Retangulo outro) {
        long larguraIntersecao = Math.min(direita(), outro.direita()) - Math.max(x, outro.x);
        long alturaIntersecao = Math.min(base(), outro.base()) - Math.max(y, outro.y);
        return Math.max(0, larguraIntersecao) * Math.max(0, alturaIntersecao);
    }

    public double fracaoCobertaPor(Retangulo outro) {
        long area = (long) largura * altura;
        return (double) areaIntersecao(outro) / area;
    }

    private long direita() {
        return (long) x + largura;
    }

    private long base() {
        return (long) y + altura;
    }
}

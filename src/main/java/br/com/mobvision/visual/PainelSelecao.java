package br.com.mobvision.visual;

import br.com.mobvision.application.ResultadoAnalise;
import br.com.mobvision.domain.Retangulo;
import javafx.geometry.Point2D;
import javafx.scene.AccessibleRole;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

import java.util.function.Consumer;

final class PainelSelecao extends Region {
    private final Canvas tela = new Canvas();
    private Image imagem;
    private Retangulo regiao;
    private ResultadoAnalise resultado;
    private Point2D inicioSelecao;

    PainelSelecao(Consumer<Retangulo> aoSelecionar) {
        setMinSize(0, 0);
        tela.setAccessibleRole(AccessibleRole.IMAGE_VIEW);
        tela.setAccessibleText("Prévia da imagem para seleção da região monitorada");
        getChildren().add(tela);

        tela.setOnMouseMoved(evento -> tela.setCursor(estaNaFoto(evento) ? Cursor.CROSSHAIR : Cursor.DEFAULT));
        tela.setOnMousePressed(evento -> {
            if (evento.getButton() == MouseButton.PRIMARY && estaNaFoto(evento)) {
                inicioSelecao = new Point2D(evento.getX(), evento.getY());
            }
        });
        tela.setOnMouseDragged(evento -> {
            if (inicioSelecao != null && evento.isPrimaryButtonDown()) {
                desenhar(enquadramento().regiao(inicioSelecao.getX(), inicioSelecao.getY(),
                        evento.getX(), evento.getY()).orElse(null));
            }
        });
        tela.setOnMouseReleased(evento -> {
            if (inicioSelecao != null && evento.getButton() == MouseButton.PRIMARY) {
                enquadramento().regiao(inicioSelecao.getX(), inicioSelecao.getY(), evento.getX(), evento.getY())
                        .ifPresent(aoSelecionar);
                inicioSelecao = null;
                desenhar(regiao);
            }
        });
    }

    void mostrar(Image imagem) {
        this.imagem = imagem;
        inicioSelecao = null;
        resultado = null;
        selecionar(null);
    }

    void selecionar(Retangulo regiao) {
        this.regiao = regiao;
        desenhar(regiao);
    }

    void mostrarResultado(ResultadoAnalise resultado) {
        this.resultado = resultado;
        desenhar(regiao);
    }

    @Override
    protected void layoutChildren() {
        if (tela.getWidth() != getWidth() || tela.getHeight() != getHeight()) {
            inicioSelecao = null;
            tela.setWidth(getWidth());
            tela.setHeight(getHeight());
        }
        desenhar(regiao);
    }

    private boolean estaNaFoto(MouseEvent evento) {
        return imagem != null && enquadramento().contem(evento.getX(), evento.getY());
    }

    private EnquadramentoImagem enquadramento() {
        return EnquadramentoImagem.centralizar((int) imagem.getWidth(), (int) imagem.getHeight(),
                tela.getWidth(), tela.getHeight());
    }

    private void desenhar(Retangulo caixa) {
        GraphicsContext desenho = tela.getGraphicsContext2D();
        desenho.clearRect(0, 0, tela.getWidth(), tela.getHeight());
        if (imagem == null || tela.getWidth() <= 0 || tela.getHeight() <= 0) {
            return;
        }

        EnquadramentoImagem ajuste = enquadramento();
        double escala = ajuste.escala();
        double esquerda = ajuste.esquerda();
        double topo = ajuste.topo();
        double largura = imagem.getWidth() * escala;
        double altura = imagem.getHeight() * escala;
        desenho.drawImage(imagem, esquerda, topo, largura, altura);
        if (caixa != null) {
            double x = esquerda + caixa.x() * escala;
            double y = topo + caixa.y() * escala;
            double larguraCaixa = caixa.largura() * escala;
            double alturaCaixa = caixa.altura() * escala;
            desenho.setFill(Color.rgb(8, 21, 25, 0.46));
            desenho.fillRect(esquerda, topo, largura, y - topo);
            desenho.fillRect(esquerda, y + alturaCaixa, largura, topo + altura - y - alturaCaixa);
            desenho.fillRect(esquerda, y, x - esquerda, alturaCaixa);
            desenho.fillRect(x + larguraCaixa, y, esquerda + largura - x - larguraCaixa, alturaCaixa);
            desenho.setStroke(Color.rgb(7, 33, 34));
            desenho.setLineWidth(5);
            desenho.strokeRect(x, y, larguraCaixa, alturaCaixa);
            desenho.setStroke(Color.rgb(89, 242, 205));
            desenho.setLineWidth(2);
            desenho.strokeRect(x, y, larguraCaixa, alturaCaixa);
        }

        if (resultado != null) {
            desenho.setStroke(Color.WHITESMOKE);
            desenho.setLineWidth(2);
            for (var deteccao : resultado.deteccoes()) {
                contorno(desenho, deteccao.caixa(), ajuste);
            }
            desenho.setStroke(Color.rgb(255, 186, 82));
            desenho.setLineWidth(3);
            desenho.setLineDashes(8, 4);
            for (var obstrucao : resultado.obstrucoes()) {
                contorno(desenho, obstrucao.deteccao().caixa(), ajuste);
            }
            desenho.setLineDashes();
        }
    }

    private static void contorno(GraphicsContext desenho, Retangulo caixa, EnquadramentoImagem ajuste) {
        double escala = ajuste.escala();
        desenho.strokeRect(ajuste.esquerda() + caixa.x() * escala, ajuste.topo() + caixa.y() * escala,
                caixa.largura() * escala, caixa.altura() * escala);
    }
}

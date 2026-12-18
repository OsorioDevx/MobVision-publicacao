package br.com.mobvision.visual;

import br.com.mobvision.application.ResultadoAnalise;
import br.com.mobvision.domain.CriteriosObstrucao;
import br.com.mobvision.domain.Retangulo;
import br.com.mobvision.infrastructure.AnaliseComYolo;
import br.com.mobvision.infrastructure.AnaliseVideo;
import br.com.mobvision.infrastructure.AnotadorOpenCv;
import br.com.mobvision.infrastructure.ExportadorVideo;
import br.com.mobvision.infrastructure.ImagemOpenCv;
import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.concurrent.Task;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class SeletorRegiao extends Application {
    private static final PseudoClass ERRO = PseudoClass.getPseudoClass("erro");
    private static final List<String> EXTENSOES_VIDEO = List.of(".mp4", ".mov", ".mkv", ".avi", ".webm");

    private final TextField x = new TextField();
    private final TextField y = new TextField();
    private final TextField largura = new TextField();
    private final TextField altura = new TextField();
    private final TextField argumento = new TextField();
    private final Label arquivo = new Label("Nenhum arquivo aberto");
    private final Label dimensoes = new Label();
    private final Label mensagem = new Label();
    private final Label convite = new Label("Abra uma foto ou um vídeo para marcar a rampa");
    private final PainelResultado painelResultado = new PainelResultado();
    private final BooleanProperty midiaAberta = new SimpleBooleanProperty();
    private final BooleanProperty videoAberto = new SimpleBooleanProperty();
    private final BooleanProperty ocupado = new SimpleBooleanProperty();
    private final Button cancelarVideo = new Button("Cancelar análise");
    private final AtomicBoolean cancelamento = new AtomicBoolean();
    private final ObjectProperty<ResultadoAnalise> resultadoExportavel = new SimpleObjectProperty<>();
    private final ObjectProperty<AnaliseVideo.Resultado> videoExportavel = new SimpleObjectProperty<>();
    private final PainelSelecao painel = new PainelSelecao(regiao -> {
        atualizarSelecao(regiao);
        informar("Seleção atualizada.", false);
    });

    private Path caminhoAtual;
    private ImagemOpenCv imagemAtual;
    private WritableImage previaAtual;
    private Retangulo regiaoAtual;

    @Override
    public void start(Stage janela) {
        Button abrir = new Button("Abrir imagem…");
        abrir.setId("abrir-imagem");
        abrir.setOnAction(evento -> escolherImagem(janela));
        abrir.disableProperty().bind(ocupado);
        Button abrirVideo = new Button("Abrir vídeo…");
        abrirVideo.setId("abrir-video");
        abrirVideo.setOnAction(evento -> escolherVideo(janela));
        abrirVideo.disableProperty().bind(ocupado);
        Region espacoCabecalho = new Region();
        HBox.setHgrow(espacoCabecalho, Priority.ALWAYS);
        Label nome = new Label("MobVision");
        nome.getStyleClass().add("marca");
        Label tarefa = new Label("Análise de acessibilidade urbana");
        tarefa.getStyleClass().add("tarefa");
        HBox cabecalho = new HBox(12, new VBox(2, nome, tarefa), espacoCabecalho, abrir, abrirVideo);
        cabecalho.getStyleClass().add("cabecalho");
        cabecalho.setAlignment(Pos.CENTER_LEFT);

        StackPane quadro = new StackPane(painel, convite);
        painel.setId("painel-selecao");
        painel.mouseTransparentProperty().bind(ocupado);
        convite.setMouseTransparent(true);
        convite.getStyleClass().add("convite");
        quadro.getStyleClass().add("quadro");
        VBox.setVgrow(quadro, Priority.ALWAYS);
        Region espacoInfo = new Region();
        HBox.setHgrow(espacoInfo, Priority.ALWAYS);
        arquivo.setMinWidth(0);
        HBox info = new HBox(12, arquivo, espacoInfo, dimensoes);
        info.setAlignment(Pos.CENTER_LEFT);
        info.getStyleClass().add("info-foto");
        VBox visualizacao = new VBox(10, quadro, info);
        HBox.setHgrow(visualizacao, Priority.ALWAYS);

        HBox corpo = new HBox(18, visualizacao, criarControles(janela));
        corpo.setPadding(new Insets(18));
        BorderPane raiz = new BorderPane(corpo);
        raiz.setTop(cabecalho);
        Scene cena = new Scene(raiz, 1160, 720);
        cena.getStylesheets().add(SeletorRegiao.class.getResource("seletor.css").toExternalForm());
        cena.getAccelerators().put(new KeyCodeCombination(KeyCode.O, KeyCombination.SHORTCUT_DOWN), abrir::fire);
        janela.setTitle("MobVision · Análise de mídia local");
        janela.setMinWidth(820);
        janela.setMinHeight(560);
        janela.setScene(cena);
        janela.show();

        List<String> argumentosIniciais = getParameters().getRaw();
        if (argumentosIniciais.size() == 1) {
            try {
                Path caminho = Path.of(argumentosIniciais.getFirst());
                String nomeArquivo = caminho.toString().toLowerCase(Locale.ROOT);
                if (EXTENSOES_VIDEO.stream().anyMatch(nomeArquivo::endsWith)) {
                    abrirVideo(caminho);
                } else {
                    abrirImagem(caminho);
                }
            } catch (InvalidPathException falha) {
                informar("O caminho informado é inválido.", true);
            }
        } else if (!argumentosIniciais.isEmpty()) {
            informar("Informe apenas um caminho de imagem ou vídeo.", true);
        }
    }

    private ScrollPane criarControles(Stage janela) {
        Label titulo = new Label("Região monitorada");
        titulo.getStyleClass().add("titulo-painel");
        Label orientacao = new Label();
        orientacao.textProperty().bind(Bindings.when(videoAberto)
                .then("Marque a rampa no quadro inicial. Use vídeos com câmera fixa.")
                .otherwise("Arraste na foto ou informe as coordenadas em pixels."));
        orientacao.setWrapText(true);
        orientacao.getStyleClass().add("orientacao");

        GridPane campos = new GridPane();
        campos.setHgap(12);
        campos.setVgap(10);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints coluna = new ColumnConstraints();
            coluna.setPercentWidth(50);
            campos.getColumnConstraints().add(coluna);
        }
        campos.add(campo("X", "coordenada-x", x), 0, 0);
        campos.add(campo("Y", "coordenada-y", y), 1, 0);
        campos.add(campo("Largura", "largura", largura), 0, 1);
        campos.add(campo("Altura", "altura", altura), 1, 1);

        Button aplicar = new Button("Aplicar coordenadas");
        aplicar.setId("aplicar-coordenadas");
        aplicar.setOnAction(evento -> aplicarCampos());
        Button limpar = new Button("Limpar");
        limpar.setId("limpar-regiao");
        limpar.setOnAction(evento -> {
            atualizarSelecao(null);
            informar("Seleção limpa.", false);
        });

        Button analisar = new Button("Analisar região");
        analisar.setId("analisar-regiao");
        analisar.getStyleClass().add("acao-principal");
        analisar.setMaxWidth(Double.MAX_VALUE);
        analisar.setOnAction(evento -> analisarRegiao());
        analisar.textProperty().bind(Bindings.when(videoAberto).then("Analisar vídeo").otherwise("Analisar região"));

        cancelarVideo.setId("cancelar-video");
        cancelarVideo.setVisible(false);
        cancelarVideo.managedProperty().bind(cancelarVideo.visibleProperty());
        cancelarVideo.setOnAction(evento -> {
            cancelamento.set(true);
            cancelarVideo.setDisable(true);
            informar("Cancelando…", false);
        });

        Button salvar = new Button("Salvar imagem anotada…");
        salvar.setId("salvar-imagem-anotada");
        salvar.setMaxWidth(Double.MAX_VALUE);
        salvar.visibleProperty().bind(resultadoExportavel.isNotNull());
        salvar.managedProperty().bind(salvar.visibleProperty());
        salvar.disableProperty().bind(ocupado);
        salvar.setOnAction(evento -> salvarImagemAnotada(janela));

        Button salvarVideo = new Button("Salvar vídeo anotado…");
        salvarVideo.setId("salvar-video-anotado");
        salvarVideo.setMaxWidth(Double.MAX_VALUE);
        salvarVideo.visibleProperty().bind(videoExportavel.isNotNull());
        salvarVideo.managedProperty().bind(salvarVideo.visibleProperty());
        salvarVideo.disableProperty().bind(ocupado);
        salvarVideo.setOnAction(evento -> salvarVideoAnotado(janela));

        Label rotulo = new Label("Argumento para o terminal");
        rotulo.setLabelFor(argumento);
        argumento.setId("argumento-terminal");
        argumento.setEditable(false);
        argumento.setPromptText("--regiao x,y,largura,altura");
        Button copiar = new Button("Copiar --regiao");
        copiar.setId("copiar-regiao");
        copiar.setMaxWidth(Double.MAX_VALUE);
        copiar.setOnAction(evento -> copiarArgumento());
        VBox controles = new VBox(12, campos, new HBox(8, aplicar, limpar), analisar);
        controles.disableProperty().bind(midiaAberta.not().or(ocupado));
        VBox exportacao = new VBox(6, rotulo, argumento, copiar);
        exportacao.disableProperty().bind(controles.disableProperty());
        exportacao.visibleProperty().bind(videoAberto.not());
        exportacao.managedProperty().bind(exportacao.visibleProperty());

        mensagem.setId("mensagem");
        mensagem.setWrapText(true);
        ProgressIndicator progresso = new ProgressIndicator();
        progresso.setPrefSize(22, 22);
        progresso.setMaxSize(22, 22);
        progresso.visibleProperty().bind(ocupado);
        progresso.managedProperty().bind(progresso.visibleProperty());
        HBox linhaMensagem = new HBox(8, progresso, mensagem);
        linhaMensagem.setAlignment(Pos.CENTER_LEFT);
        linhaMensagem.visibleProperty().bind(mensagem.textProperty().isNotEmpty());
        linhaMensagem.managedProperty().bind(linhaMensagem.visibleProperty());
        VBox lateral = new VBox(14, titulo, orientacao, controles, linhaMensagem, cancelarVideo,
                painelResultado, salvar, salvarVideo, exportacao);
        lateral.getStyleClass().add("lateral");
        ScrollPane rolagem = new ScrollPane(lateral);
        rolagem.getStyleClass().add("lateral-rolavel");
        rolagem.setFitToWidth(true);
        rolagem.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        rolagem.setPrefWidth(328);
        rolagem.setMinWidth(328);
        rolagem.setMaxWidth(328);
        return rolagem;
    }

    private VBox campo(String nome, String id, TextField entrada) {
        Label rotulo = new Label(nome);
        rotulo.setLabelFor(entrada);
        entrada.setId(id);
        entrada.setPrefColumnCount(5);
        entrada.setOnAction(evento -> aplicarCampos());
        entrada.textProperty().addListener((observavel, anterior, atual) -> {
            argumento.clear();
            limparResultado();
        });
        return new VBox(5, rotulo, entrada);
    }

    private void escolherImagem(Stage janela) {
        FileChooser dialogo = new FileChooser();
        dialogo.setTitle("Abrir imagem da rampa");
        dialogo.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Imagens", "*.jpg", "*.jpeg", "*.png", "*.bmp", "*.webp"),
                new FileChooser.ExtensionFilter("Todos os arquivos", "*"));
        usarPastaDaFoto(dialogo);
        File escolhido = dialogo.showOpenDialog(janela);
        if (escolhido != null) {
            abrirImagem(escolhido.toPath());
        }
    }

    private void usarPastaDaFoto(FileChooser dialogo) {
        if (caminhoAtual != null) {
            File pasta = caminhoAtual.toAbsolutePath().getParent().toFile();
            if (pasta.isDirectory()) {
                dialogo.setInitialDirectory(pasta);
            }
        }
    }

    private void escolherVideo(Stage janela) {
        FileChooser dialogo = new FileChooser();
        dialogo.setTitle("Abrir vídeo local");
        dialogo.getExtensionFilters().add(new FileChooser.ExtensionFilter("Vídeos", EXTENSOES_VIDEO.stream()
                .map(sufixo -> "*" + sufixo).toList()));
        usarPastaDaFoto(dialogo);
        File escolhido = dialogo.showOpenDialog(janela);
        if (escolhido != null) {
            abrirVideo(escolhido.toPath());
        }
    }

    private void abrirVideo(Path caminho) {
        Task<AnaliseVideo.Quadro> tarefa = new Task<>() {
            @Override
            protected AnaliseVideo.Quadro call() throws IOException, InterruptedException {
                return AnaliseVideo.previa(caminho);
            }
        };
        executarTarefa(tarefa, "Lendo o primeiro quadro…", quadro -> {
            WritableImage previa = carregarPixels(quadro.largura(), quadro.altura(), quadro.pixelsBgra());
            fecharImagem();
            mostrarMidia(caminho, previa, true);
        }, falha -> informar(detalhe(falha), true));
    }

    private void abrirImagem(Path caminho) {
        ImagemOpenCv original = null;
        try {
            original = ImagemOpenCv.abrir(caminho);
            WritableImage previa = carregarPixels(original.largura(), original.altura(), original.copiarPixelsBgra());
            fecharImagem();
            imagemAtual = original;
            original = null;
            mostrarMidia(caminho, previa, false);
        } catch (IOException | RuntimeException | LinkageError falha) {
            String detalhe = falha.getMessage();
            informar(detalhe == null ? "Não foi possível abrir a imagem." : detalhe, true);
        } finally {
            if (original != null) {
                original.close();
            }
        }
    }

    private static WritableImage carregarPixels(int largura, int altura, byte[] pixelsBgra) {
        WritableImage previa = new WritableImage(largura, altura);
        previa.getPixelWriter().setPixels(0, 0, largura, altura, PixelFormat.getByteBgraInstance(),
                pixelsBgra, 0, largura * 4);
        return previa;
    }

    private void mostrarMidia(Path caminho, WritableImage previa, boolean video) {
        caminhoAtual = caminho;
        previaAtual = previa;
        videoAberto.set(video);
        limparResultado();
        painel.mostrar(previa);
        arquivo.setText(caminho.getFileName().toString());
        dimensoes.setText((int) previa.getWidth() + " × " + (int) previa.getHeight() + " px");
        convite.setVisible(false);
        midiaAberta.set(true);
        atualizarSelecao(null);
        informar("", false);
    }

    private boolean aplicarCampos() {
        try {
            Retangulo regiao = new Retangulo(Integer.parseInt(x.getText().strip()), Integer.parseInt(y.getText().strip()),
                    Integer.parseInt(largura.getText().strip()), Integer.parseInt(altura.getText().strip()));
            if (!regiao.cabeNaImagem((int) previaAtual.getWidth(), (int) previaAtual.getHeight())) {
                informar("A região precisa caber no quadro exibido.", true);
                return false;
            }
            atualizarSelecao(regiao);
            informar("Seleção atualizada.", false);
            return true;
        } catch (NumberFormatException falha) {
            informar("Preencha os quatro campos com números inteiros.", true);
        } catch (IllegalArgumentException falha) {
            informar(falha.getMessage(), true);
        }
        return false;
    }

    private void atualizarSelecao(Retangulo regiao) {
        if (!Objects.equals(regiaoAtual, regiao)) {
            limparResultado();
        }
        regiaoAtual = regiao;
        painel.selecionar(regiao);
        if (regiao == null) {
            List.of(x, y, largura, altura, argumento).forEach(TextField::clear);
        } else {
            x.setText(Integer.toString(regiao.x()));
            y.setText(Integer.toString(regiao.y()));
            largura.setText(Integer.toString(regiao.largura()));
            altura.setText(Integer.toString(regiao.altura()));
            argumento.setText("--regiao %d,%d,%d,%d".formatted(regiao.x(), regiao.y(), regiao.largura(), regiao.altura()));
        }
    }

    private void analisarRegiao() {
        if (!aplicarCampos()) {
            return;
        }

        limparResultado();
        if (videoAberto.get()) {
            analisarVideo();
            return;
        }
        ImagemOpenCv copia;
        try {
            copia = imagemAtual.copiar();
        } catch (RuntimeException | LinkageError falha) {
            painelResultado.mostrarFalha("Não foi possível preparar a foto. " + detalhe(falha));
            return;
        }
        Retangulo regiao = regiaoAtual;
        Task<ResultadoAnalise> tarefa = new Task<>() {
            @Override
            protected ResultadoAnalise call() {
                try (copia) {
                    return AnaliseComYolo.analisar(copia, regiao, AnaliseComYolo.MODELO_PADRAO,
                            CriteriosObstrucao.padrao());
                }
            }
        };
        executarTarefa(tarefa, "Analisando imagem…", resultado -> {
            painelResultado.mostrar(resultado);
            painel.mostrarResultado(resultado);
            if (resultado.motivo().isEmpty()) {
                resultadoExportavel.set(resultado);
            }
        }, falha -> painelResultado.mostrarFalha(detalhe(falha)));
    }

    private void analisarVideo() {
        Path caminho = caminhoAtual;
        Retangulo regiao = regiaoAtual;
        int larguraQuadro = (int) previaAtual.getWidth();
        int alturaQuadro = (int) previaAtual.getHeight();
        habilitarCancelamento("Cancelar análise");

        Task<AnaliseVideo.Resultado> tarefa = new Task<>() {
            @Override
            protected AnaliseVideo.Resultado call() throws IOException, InterruptedException {
                return AnaliseVideo.analisar(caminho, AnaliseComYolo.MODELO_PADRAO, regiao,
                        larguraQuadro, alturaQuadro, cancelamento::get,
                        total -> updateMessage("Quadros analisados: " + total));
            }
        };
        tarefa.messageProperty().addListener((observavel, anterior, atual) -> {
            if (ocupado.get() && !cancelamento.get()) {
                informar(atual, false);
            }
        });
        executarTarefa(tarefa, "Analisando vídeo…", resultado -> {
            cancelarVideo.setVisible(false);
            var quadro = resultado.quadroExibido();
            painel.mostrar(carregarPixels(quadro.largura(), quadro.altura(), quadro.pixelsBgra()));
            painel.selecionar(regiao);
            painel.mostrarResultado(resultado.analiseExibida());
            painelResultado.mostrarVideo(resultado);
            videoExportavel.set(resultado);
        }, falha -> {
            cancelarVideo.setVisible(false);
            if (falha instanceof CancellationException) {
                informar(detalhe(falha), false);
            } else {
                painelResultado.mostrarFalha(detalhe(falha));
            }
        });
    }

    private void salvarImagemAnotada(Stage janela) {
        ResultadoAnalise resultado = resultadoExportavel.get();
        Retangulo regiao = regiaoAtual;

        FileChooser dialogo = new FileChooser();
        dialogo.setTitle("Salvar imagem anotada");
        dialogo.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG ou JPEG", "*.png", "*.jpg", "*.jpeg"));
        dialogo.setInitialFileName(nomeComSufixo("-anotada.png"));
        usarPastaDaFoto(dialogo);
        File escolhido = dialogo.showSaveDialog(janela);
        if (escolhido == null) {
            return;
        }

        Path caminho = escolhido.toPath();
        Path destino = escolhido.getName().lastIndexOf('.') > 0 ? caminho
                : caminho.resolveSibling(escolhido.getName() + ".png");
        ImagemOpenCv copia;
        try {
            copia = imagemAtual.copiar();
        } catch (RuntimeException | LinkageError falha) {
            informar("Falha ao salvar a imagem anotada. " + detalhe(falha), true);
            return;
        }

        Task<Void> tarefa = new Task<>() {
            @Override
            protected Void call() throws IOException {
                try (copia) {
                    AnotadorOpenCv.salvar(copia, regiao, resultado, destino);
                    return null;
                }
            }
        };
        executarTarefa(tarefa, "Salvando imagem anotada…",
                ignorado -> informar("Imagem anotada salva em " + destino.toAbsolutePath(), false),
                falha -> informar("Falha ao salvar a imagem anotada. " + detalhe(falha), true));
    }

    private void salvarVideoAnotado(Stage janela) {
        AnaliseVideo.Resultado resultado = videoExportavel.get();
        FileChooser dialogo = new FileChooser();
        dialogo.setTitle("Salvar vídeo anotado");
        dialogo.getExtensionFilters().add(new FileChooser.ExtensionFilter("Vídeo MP4", "*.mp4"));
        dialogo.setInitialFileName(nomeComSufixo("-anotado.mp4"));
        usarPastaDaFoto(dialogo);
        File escolhido = dialogo.showSaveDialog(janela);
        if (escolhido == null) {
            return;
        }

        Path caminho = escolhido.toPath();
        Path destino = escolhido.getName().lastIndexOf('.') > 0 ? caminho
                : caminho.resolveSibling(escolhido.getName() + ".mp4");
        habilitarCancelamento("Cancelar gravação");
        Task<Void> tarefa = new Task<>() {
            @Override
            protected Void call() throws IOException, InterruptedException {
                ExportadorVideo.salvar(resultado, destino, cancelamento::get);
                return null;
            }
        };
        executarTarefa(tarefa, "Gravando vídeo anotado…", ignorado -> {
            cancelarVideo.setVisible(false);
            informar("Vídeo anotado salvo em " + destino.toAbsolutePath(), false);
        }, falha -> {
            cancelarVideo.setVisible(false);
            if (falha instanceof CancellationException) {
                informar(detalhe(falha), false);
            } else {
                informar("Falha ao salvar o vídeo anotado. " + detalhe(falha), true);
            }
        });
    }

    private String nomeComSufixo(String sufixo) {
        String nome = caminhoAtual.getFileName().toString();
        int ponto = nome.lastIndexOf('.');
        return (ponto > 0 ? nome.substring(0, ponto) : nome) + sufixo;
    }

    private void habilitarCancelamento(String texto) {
        cancelamento.set(false);
        cancelarVideo.setText(texto);
        cancelarVideo.setDisable(false);
        cancelarVideo.setVisible(true);
    }

    private <T> void executarTarefa(Task<T> tarefa, String andamento, Consumer<T> aoConcluir,
                                   Consumer<Throwable> aoFalhar) {
        tarefa.setOnSucceeded(evento -> {
            ocupado.set(false);
            informar("", false);
            aoConcluir.accept(tarefa.getValue());
        });
        tarefa.setOnFailed(evento -> {
            ocupado.set(false);
            informar("", false);
            aoFalhar.accept(tarefa.getException());
        });
        ocupado.set(true);
        informar(andamento, false);
        Thread.ofPlatform().name("mobvision-processamento").daemon(false).start(tarefa);
    }

    private void limparResultado() {
        resultadoExportavel.set(null);
        videoExportavel.set(null);
        if (painelResultado.isVisible()) {
            painelResultado.setVisible(false);
            if (videoAberto.get()) {
                painel.mostrar(previaAtual);
                painel.selecionar(regiaoAtual);
            } else {
                painel.mostrarResultado(null);
            }
        }
    }

    @Override
    public void stop() {
        cancelamento.set(true);
        fecharImagem();
    }

    private void fecharImagem() {
        if (imagemAtual != null) {
            imagemAtual.close();
            imagemAtual = null;
        }
    }

    private static String detalhe(Throwable falha) {
        String mensagem = falha.getMessage();
        return mensagem == null || mensagem.isBlank() ? falha.getClass().getSimpleName() : mensagem;
    }

    private void copiarArgumento() {
        if (aplicarCampos()) {
            ClipboardContent conteudo = new ClipboardContent();
            conteudo.putString(argumento.getText());
            boolean copiado = Clipboard.getSystemClipboard().setContent(conteudo);
            if (copiado) {
                informar("Argumento copiado para a área de transferência.", false);
            } else {
                argumento.selectAll();
                argumento.requestFocus();
                informar("Selecione o argumento e copie pelo teclado.", true);
            }
        }
    }

    private void informar(String texto, boolean erro) {
        mensagem.setText(texto);
        mensagem.pseudoClassStateChanged(ERRO, erro);
    }
}

package br.com.mobvision.infrastructure;

import br.com.mobvision.application.ResultadoAnalise;
import br.com.mobvision.domain.Deteccao;
import br.com.mobvision.domain.Retangulo;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

final class AnotacoesVideo {
    private static final String REGIAO = "FFE600";
    private static final String DETECCAO = "EBEBEB";
    private static final String OBSTRUCAO = "006EFF";

    private AnotacoesVideo() {
    }

    static void escrever(Path arquivo, AnaliseVideo.Resultado video, long inicioVideo, BooleanSupplier cancelado)
            throws IOException {
        int largura = video.quadroExibido().largura();
        int altura = video.quadroExibido().altura();
        int fonte = Math.max(12, altura / 36);
        int traco = Math.max(2, altura / 420);
        try (BufferedWriter ass = Files.newBufferedWriter(arquivo)) {
            ass.write("""
                    [Script Info]
                    ScriptType: v4.00+
                    PlayResX: %d
                    PlayResY: %d
                    WrapStyle: 2
                    ScaledBorderAndShadow: yes

                    [V4+ Styles]
                    Format: Name,Fontname,Fontsize,PrimaryColour,SecondaryColour,OutlineColour,BackColour,Bold,Italic,Underline,StrikeOut,ScaleX,ScaleY,Spacing,Angle,BorderStyle,Outline,Shadow,Alignment,MarginL,MarginR,MarginV,Encoding
                    Style: Rotulo,DejaVu Sans,%d,&H00FFFFFF,&H00FFFFFF,&H000B0B0B,&H00000000,0,0,0,0,100,100,0,0,1,2,0,7,0,0,0,1

                    [Events]
                    Format: Layer,Start,End,Style,Name,MarginL,MarginR,MarginV,Effect,Text
                    """.formatted(largura, altura, fonte));

            long fimVideo = inicioVideo + video.analisados() * 100L;
            Retangulo regiao = video.regiao();
            contorno(ass, 0, fimVideo, regiao, REGIAO, traco, 1);
            int topoRotulo = regiao.y() >= fonte * 2 ? regiao.y() - fonte * 2 : regiao.y() + traco;
            texto(ass, 0, fimVideo, regiao.x() + traco, topoRotulo, "Região monitorada");

            for (int segundo = 0; segundo < video.analisados(); segundo++) {
                ExportadorVideo.verificarCancelamento(cancelado);
                ResultadoAnalise amostra = video.amostras().get(segundo);
                long fim = inicioVideo + (segundo + 1L) * 100;
                long inicio = segundo == 0 ? 0 : fim - 100;
                var obstrucoes = amostra.obstrucoes().stream().map(ResultadoAnalise.Obstrucao::deteccao)
                        .collect(Collectors.toSet());
                for (Deteccao deteccao : amostra.deteccoes()) {
                    boolean sinalizada = obstrucoes.contains(deteccao);
                    Retangulo caixa = deteccao.caixa();
                    contorno(ass, inicio, fim, caixa, sinalizada ? OBSTRUCAO : DETECCAO, sinalizada ? traco * 2 : traco, 0);
                    String nome = String.format(Locale.forLanguageTag("pt-BR"), "%s%s %.1f%%",
                            sinalizada ? "Possível obstrução · " : "", deteccao.categoria(), deteccao.confianca() * 100);
                    int x = Math.max(0, Math.min(caixa.x() + traco, largura - nome.length() * fonte * 3 / 5));
                    int y = Math.clamp(caixa.y() - fonte * 2, fonte * 2, Math.max(fonte * 2, altura - fonte * 2));
                    texto(ass, inicio, fim, x, y, nome);
                }
                texto(ass, inicio, fim, traco * 4, traco * 4, "Amostra · %d s".formatted(segundo));
            }
        }
    }

    private static void contorno(BufferedWriter ass, long inicio, long fim, Retangulo r, String cor, int traco, int camada)
            throws IOException {
        int largura = r.largura();
        int altura = r.altura();
        String desenho = "{\\an7\\pos(%d,%d)\\bord0\\1c&H%s&\\p1}m 0 0 l %d 0 %d %d 0 %d 0 0"
                .formatted(r.x(), r.y(), cor, largura, largura, altura, altura);
        if (largura > 2 * traco && altura > 2 * traco) {
            // O segundo caminho tem orientação oposta e recorta o interior do retângulo.
            desenho += " m %d %d l %d %d %d %d %d %d %d %d".formatted(traco, traco, traco, altura - traco,
                    largura - traco, altura - traco, largura - traco, traco, traco, traco);
        }
        evento(ass, inicio, fim, desenho, camada);
    }

    private static void texto(BufferedWriter ass, long inicio, long fim, int x, int y, String texto) throws IOException {
        evento(ass, inicio, fim, "{\\an7\\pos(%d,%d)}%s".formatted(x, y, texto), 2);
    }

    private static void evento(BufferedWriter ass, long inicio, long fim, String desenho, int camada) throws IOException {
        ass.write("Dialogue: %d,%s,%s,Rotulo,,0,0,0,,%s%n".formatted(camada, tempo(inicio), tempo(fim), desenho));
    }

    private static String tempo(long centesimos) {
        return String.format(Locale.ROOT, "%d:%02d:%02d.%02d", centesimos / 360000, centesimos / 6000 % 60,
                centesimos / 100 % 60, centesimos % 100);
    }
}

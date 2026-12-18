package br.com.mobvision.infrastructure;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

final class LeitorVideo implements AutoCloseable {
    static final String FORMATOS = "mov,matroska,webm,avi";
    private static final int CABECALHO_BMP = 14;
    private final Process processo;
    private final InputStream quadros;
    private final FutureTask<String> diagnostico;

    LeitorVideo(Path arquivo, boolean apenasPrimeiro) throws IOException {
        if (!Files.isRegularFile(arquivo) || !Files.isReadable(arquivo)) {
            throw new IOException("Vídeo indisponível para leitura: " + arquivo);
        }

        var comando = new ArrayList<>(List.of("ffmpeg", "-nostdin", "-hide_banner", "-loglevel", "error", "-xerror",
                "-protocol_whitelist", "file,pipe", "-format_whitelist", FORMATOS,
                "-i", arquivo.toAbsolutePath().toString(), "-map", "0:V:0",
                "-vf", "setpts=PTS-STARTPTS,fps=1:start_time=0:round=up:eof_action=pass"));
        if (apenasPrimeiro) {
            comando.addAll(List.of("-frames:v", "1"));
        }
        comando.addAll(List.of("-c:v", "bmp", "-threads", "1", "-f", "image2pipe", "pipe:1"));

        try {
            processo = new ProcessBuilder(comando).start();
        } catch (IOException falha) {
            throw new IOException("Não foi possível iniciar o FFmpeg. Confira se ffmpeg está disponível no PATH.", falha);
        }
        quadros = new BufferedInputStream(processo.getInputStream());
        diagnostico = new FutureTask<>(() -> {
            try (InputStream erros = processo.getErrorStream()) {
                byte[] inicio = erros.readNBytes(4096);
                erros.transferTo(OutputStream.nullOutputStream());
                return new String(inicio, StandardCharsets.UTF_8).strip();
            }
        });
        Thread.ofVirtual().name("mobvision-ffmpeg-erros").start(diagnostico);
    }

    ImagemOpenCv ler() throws IOException, InterruptedException {
        byte[] cabecalho = quadros.readNBytes(CABECALHO_BMP);
        if (cabecalho.length == 0) {
            verificarConclusao();
            return null;
        }
        if (cabecalho.length != CABECALHO_BMP || cabecalho[0] != 'B' || cabecalho[1] != 'M') {
            throw new IOException("O FFmpeg retornou um quadro incompleto ou inválido.");
        }
        int tamanho = ByteBuffer.wrap(cabecalho).order(ByteOrder.LITTLE_ENDIAN).getInt(2);
        if (tamanho <= CABECALHO_BMP) {
            throw new IOException("O FFmpeg retornou um quadro com tamanho inválido.");
        }
        byte[] bmp = new byte[tamanho];
        System.arraycopy(cabecalho, 0, bmp, 0, CABECALHO_BMP);
        int tamanhoDados = tamanho - CABECALHO_BMP;
        if (quadros.readNBytes(bmp, CABECALHO_BMP, tamanhoDados) != tamanhoDados) {
            throw new IOException("O FFmpeg interrompeu a leitura de um quadro.");
        }
        return ImagemOpenCv.decodificarQuadro(bmp);
    }

    void verificarConclusao() throws IOException, InterruptedException {
        if (processo.waitFor() != 0) {
            String detalhe;
            try {
                detalhe = diagnostico.get();
            } catch (ExecutionException falha) {
                detalhe = "";
            }
            throw new IOException(detalhe.isEmpty() ? "O FFmpeg não conseguiu ler o vídeo."
                    : "O FFmpeg não conseguiu ler o vídeo. " + detalhe);
        }
    }

    @Override
    public void close() throws IOException {
        processo.destroyForcibly();
        quadros.close();
    }
}

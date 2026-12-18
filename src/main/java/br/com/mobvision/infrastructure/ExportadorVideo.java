package br.com.mobvision.infrastructure;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import static java.nio.file.StandardOpenOption.CREATE_NEW;
import static java.nio.file.StandardOpenOption.WRITE;

public final class ExportadorVideo {
    private ExportadorVideo() {
    }

    public static void salvar(AnaliseVideo.Resultado video, Path destino, BooleanSupplier cancelado)
            throws IOException, InterruptedException {
        verificarCancelamento(cancelado);
        Path saida = destino.toAbsolutePath();
        if (saida.getFileName() == null || !saida.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp4")) {
            throw new IOException("Use a extensão .mp4 para o vídeo anotado.");
        }
        if (Files.exists(saida, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Já existe um arquivo nesse destino. Escolha outro nome.");
        }
        var origem = video.origem();
        origem.verificar();

        Path pasta = Files.createTempDirectory("mobvision-exportacao-");
        Path anotacoes = pasta.resolve("anotacoes.ass");
        Path renderizado = pasta.resolve("renderizado.mp4");
        Path log = pasta.resolve("processo.log");
        try {
            long inicioVideo = inicioDoVideo(origem.arquivo(), log, cancelado);
            AnotacoesVideo.escrever(anotacoes, video, inicioVideo, cancelado);
            executar(List.of("ffmpeg", "-nostdin", "-hide_banner", "-loglevel", "error", "-xerror", "-n",
                    "-protocol_whitelist", "file,pipe", "-format_whitelist", LeitorVideo.FORMATOS,
                    "-copyts", "-start_at_zero", "-i", origem.arquivo().toString(),
                    "-map", "0:V:0", "-map", "0:a:0?", "-vf", "ass=anotacoes.ass,pad=ceil(iw/2)*2:ceil(ih/2)*2",
                    "-fps_mode", "passthrough", "-enc_time_base:v", "filter",
                    "-c:v", "libx264", "-preset", "veryfast", "-crf", "20",
                    "-pix_fmt", "yuv420p", "-c:a", "aac", "-movflags", "+faststart", renderizado.toString()),
                    log, cancelado);
            origem.verificar();
            gravar(renderizado, saida, cancelado);
        } finally {
            Files.deleteIfExists(renderizado);
            Files.deleteIfExists(anotacoes);
            Files.deleteIfExists(log);
            Files.deleteIfExists(pasta);
        }
    }

    private static long inicioDoVideo(Path arquivo, Path log, BooleanSupplier cancelado)
            throws IOException, InterruptedException {
        executar(List.of("ffprobe", "-v", "error", "-protocol_whitelist", "file,pipe",
                "-format_whitelist", LeitorVideo.FORMATOS, "-select_streams", "V:0",
                "-show_entries", "stream=start_time:format=start_time", "-of", "flat", "-i", arquivo.toString()),
                log, cancelado);
        double inicioFluxo = 0;
        double inicioArquivo = 0;
        for (String linha : Files.readAllLines(log)) {
            String[] campo = linha.replace("\"", "").split("=", 2);
            if (campo.length != 2 || campo[1].equals("N/A")) {
                continue;
            }
            if (campo[0].startsWith("streams.stream.")) {
                inicioFluxo = Double.parseDouble(campo[1]);
            } else if (campo[0].equals("format.start_time")) {
                inicioArquivo = Double.parseDouble(campo[1]);
            }
        }
        // A análise começa no primeiro quadro. A exportação usa o relógio comum do vídeo e do áudio.
        return Math.max(0, Math.round((inicioFluxo - inicioArquivo) * 100));
    }

    private static void executar(List<String> comando, Path log, BooleanSupplier cancelado)
            throws IOException, InterruptedException {
        verificarCancelamento(cancelado);
        Process processo;
        try {
            processo = new ProcessBuilder(comando).directory(log.getParent().toFile())
                    .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        } catch (IOException falha) {
            throw new IOException("Não foi possível iniciar " + comando.getFirst() + ". Confira o PATH.", falha);
        }
        try {
            while (!processo.waitFor(200, TimeUnit.MILLISECONDS)) {
                verificarCancelamento(cancelado);
            }
            verificarCancelamento(cancelado);
            if (processo.exitValue() != 0) {
                try (var erros = Files.newInputStream(log)) {
                    String detalhe = new String(erros.readNBytes(4096), StandardCharsets.UTF_8).strip();
                    throw new IOException(comando.getFirst() + " falhou. " + detalhe);
                }
            }
        } finally {
            if (processo.isAlive()) {
                processo.destroyForcibly();
                processo.waitFor();
            }
        }
    }

    private static void gravar(Path renderizado, Path destino, BooleanSupplier cancelado) throws IOException {
        verificarCancelamento(cancelado);
        boolean criouArquivo = false;
        try (var saida = Files.newOutputStream(destino, CREATE_NEW, WRITE)) {
            criouArquivo = true;
            Files.copy(renderizado, saida);
            verificarCancelamento(cancelado);
        } catch (FileAlreadyExistsException falha) {
            throw new IOException("Já existe um arquivo nesse destino. Escolha outro nome.", falha);
        } catch (IOException | CancellationException falha) {
            if (criouArquivo) {
                try {
                    Files.deleteIfExists(destino);
                } catch (IOException limpeza) {
                    falha.addSuppressed(limpeza);
                }
            }
            throw falha;
        }
    }

    static void verificarCancelamento(BooleanSupplier cancelado) {
        if (cancelado.getAsBoolean()) {
            throw new CancellationException("Gravação do vídeo cancelada.");
        }
    }
}

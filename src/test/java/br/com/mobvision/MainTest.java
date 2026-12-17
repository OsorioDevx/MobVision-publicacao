package br.com.mobvision;

import br.com.mobvision.domain.CriteriosObstrucao;
import br.com.mobvision.domain.Retangulo;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainTest {
    @Test
    void usaModeloECriteriosPadraoSemSolicitarSaida() {
        OpcoesTerminal opcoes = OpcoesTerminal.ler(new String[]{"--imagem", "minha foto.jpg", "--regiao", "1,2,3,4"});

        assertEquals(Path.of("minha foto.jpg"), opcoes.imagem());
        assertEquals(new Retangulo(1, 2, 3, 4), opcoes.regiao());
        assertEquals(Path.of("models/yolo11n.onnx"), opcoes.modelo());
        assertEquals(CriteriosObstrucao.padrao(), opcoes.criterios());
        assertNull(opcoes.saida());
    }

    @Test
    void aceitaSaidaELimitesPersonalizados() {
        OpcoesTerminal opcoes = OpcoesTerminal.ler(new String[]{"--imagem", "entrada.png", "--regiao", "1, 2, 3, 4",
                "--saida", "foto anotada.jpg", "--modelo", "outro.onnx", "--confianca", "0.75", "--cobertura", "0.1",
                "--categorias", "bus, suitcase"});

        assertEquals(Path.of("foto anotada.jpg"), opcoes.saida());
        assertEquals(Path.of("outro.onnx"), opcoes.modelo());
        assertEquals(new CriteriosObstrucao(0.75, 0.1, Set.of("bus", "suitcase")), opcoes.criterios());
    }

    @Test
    void rejeitaUmaCategoriaQueOModeloNaoReconhece() {
        IllegalArgumentException falha = assertThrows(IllegalArgumentException.class, () -> OpcoesTerminal.ler(
                new String[]{"--imagem", "entrada.png", "--regiao", "1,2,3,4", "--categorias", "autobus"}));

        assertTrue(falha.getMessage().contains("Categoria COCO desconhecida"));
    }

    @Test
    void mostraAjudaSemAbrirImagemOuModelo() {
        var saida = new ByteArrayOutputStream();
        var erros = new ByteArrayOutputStream();

        int codigo = Main.executar(new String[]{"--ajuda"}, emUtf8(saida), emUtf8(erros));

        assertEquals(0, codigo);
        assertTrue(saida.toString(StandardCharsets.UTF_8).contains("--regiao"));
        assertEquals(0, erros.size());
    }

    @Test
    void informaRegiaoMalformadaComoAnaliseIndeterminada() {
        var saida = new ByteArrayOutputStream();
        var erros = new ByteArrayOutputStream();

        int codigo = Main.executar(new String[]{"--imagem", "entrada.png", "--regiao", "1,2,3"},
                emUtf8(saida), emUtf8(erros));

        assertEquals(2, codigo);
        assertTrue(erros.toString(StandardCharsets.UTF_8).contains("Resultado: INDETERMINADO"));
        assertTrue(erros.toString(StandardCharsets.UTF_8).contains("quatro inteiros em pixels"));
        assertEquals(0, saida.size());
    }

    private static PrintStream emUtf8(ByteArrayOutputStream bytes) {
        return new PrintStream(bytes, true, StandardCharsets.UTF_8);
    }
}

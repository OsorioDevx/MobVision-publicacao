package br.com.mobvision.application;

import br.com.mobvision.domain.CriteriosObstrucao;
import br.com.mobvision.domain.Deteccao;
import br.com.mobvision.domain.Retangulo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Set;

import static br.com.mobvision.application.ResultadoAnalise.Estado.INDETERMINADO;
import static br.com.mobvision.application.ResultadoAnalise.Estado.LIVRE;
import static br.com.mobvision.application.ResultadoAnalise.Estado.POSSIVEL_OBSTRUCAO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class AnalisadorObstrucaoTest {
    private static final Retangulo REGIAO = new Retangulo(5, 5, 20, 20);
    private static final Retangulo COBERTURA_35_POR_CENTO = new Retangulo(5, 5, 7, 20);
    private final AnalisadorObstrucao analisador = new AnalisadorObstrucao(CriteriosObstrucao.padrao());

    @Test
    void retornaLivreQuandoODetectorConcluiSemEncontrarObjetos() {
        ResultadoAnalise resultado = analisar();

        assertEquals(LIVRE, resultado.estado());
        assertTrue(resultado.obstrucoes().isEmpty());
        assertTrue(resultado.motivo().isEmpty());
    }

    @Test
    void retornaLivreParaCarroForaDaRegiao() {
        Deteccao carro = new Deteccao("car", 0.92, new Retangulo(30, 5, 10, 10));

        assertEquals(LIVRE, analisar(carro).estado());
    }

    @ParameterizedTest
    @ValueSource(strings = {"car", "motorcycle", "truck", "bus", "bicycle"})
    void sinalizaVeiculosDaListaPadraoComCoberturaSuficiente(String categoria) {
        Deteccao veiculo = new Deteccao(categoria, 0.92, COBERTURA_35_POR_CENTO);

        ResultadoAnalise resultado = analisar(veiculo);

        assertEquals(POSSIVEL_OBSTRUCAO, resultado.estado());
        assertEquals(List.of(new ResultadoAnalise.Obstrucao(veiculo, 0.35)), resultado.obstrucoes());
    }

    @Test
    void ignoraDeteccaoComConfiancaAbaixoDoLimite() {
        Deteccao carro = new Deteccao("car", 0.49, COBERTURA_35_POR_CENTO);

        assertEquals(LIVRE, analisar(carro).estado());
    }

    @Test
    void ignoraDeteccaoComCoberturaAbaixoDoLimite() {
        Deteccao carro = new Deteccao("car", 0.92, new Retangulo(5, 5, 4, 19));

        assertEquals(LIVRE, analisar(carro).estado());
    }

    @Test
    void sinalizaObstrucaoQuandoACoberturaAtingeExatamenteOLimite() {
        Deteccao carro = new Deteccao("car", 0.92, new Retangulo(5, 5, 4, 20));

        assertEquals(POSSIVEL_OBSTRUCAO, analisar(carro).estado());
    }

    @Test
    void consideraDeteccaoComConfiancaExatamenteNoLimite() {
        Deteccao carro = new Deteccao("car", 0.50, COBERTURA_35_POR_CENTO);

        assertEquals(POSSIVEL_OBSTRUCAO, analisar(carro).estado());
    }

    @Test
    void retornaSomenteOsObjetosQueAtendemAosCriterios() {
        Deteccao carroComBaixaConfianca = new Deteccao("car", 0.49, REGIAO);
        Deteccao caminhao = new Deteccao("truck", 0.82, COBERTURA_35_POR_CENTO);
        Deteccao bicicletaForaDaRegiao = new Deteccao("bicycle", 0.90, new Retangulo(30, 5, 10, 10));

        ResultadoAnalise resultado = analisar(carroComBaixaConfianca, caminhao, bicicletaForaDaRegiao);

        assertEquals(POSSIVEL_OBSTRUCAO, resultado.estado());
        assertEquals(List.of(new ResultadoAnalise.Obstrucao(caminhao, 0.35)), resultado.obstrucoes());
    }

    @ParameterizedTest
    @ValueSource(strings = {"person", "wheelchair"})
    void ignoraPessoaOuCadeiraDeRodasPorPadrao(String categoria) {
        assertEquals(LIVRE, analisar(new Deteccao(categoria, 0.99, REGIAO)).estado());
    }

    @Test
    void retornaIndeterminadoSemChamarODetectorQuandoARegiaoExcedeAImagem() {
        Retangulo regiaoForaDaImagem = new Retangulo(40, 40, 15, 15);

        ResultadoAnalise resultado = analisador.analisar(50, 50, regiaoForaDaImagem,
                () -> fail("O detector não deve ser chamado para uma região inválida."));

        assertEquals(INDETERMINADO, resultado.estado());
        assertTrue(resultado.motivo().orElseThrow().contains("região monitorada"));
    }

    @Test
    void retornaIndeterminadoSemChamarODetectorQuandoADimensaoDaImagemEInvalida() {
        ResultadoAnalise resultado = analisador.analisar(0, 50, REGIAO,
                () -> fail("O detector não deve ser chamado para dimensões inválidas."));

        assertEquals(INDETERMINADO, resultado.estado());
        assertTrue(resultado.motivo().orElseThrow().contains("dimensões da imagem"));
    }

    @Test
    void retornaIndeterminadoComOMotivoDaFalhaDeInferencia() {
        ResultadoAnalise resultado = analisador.analisar(50, 50, REGIAO, () -> {
            throw new DetectorDeObjetos.FalhaDeteccao("Modelo indisponível.", null);
        });

        assertEquals(INDETERMINADO, resultado.estado());
        assertTrue(resultado.motivo().orElseThrow().contains("Modelo indisponível."));
        assertTrue(resultado.obstrucoes().isEmpty());
    }

    @Test
    void retornaIndeterminadoQuandoODetectorNaoDevolveUmaListaValida() {
        ResultadoAnalise resultado = analisador.analisar(50, 50, REGIAO, () -> null);

        assertEquals(INDETERMINADO, resultado.estado());
        assertTrue(resultado.motivo().isPresent());
    }

    @Test
    void respeitaCategoriasEValoresMinimosConfigurados() {
        AnalisadorObstrucao personalizado = new AnalisadorObstrucao(
                new CriteriosObstrucao(0.40, 0.10, Set.of("suitcase")));
        Deteccao mala = new Deteccao("suitcase", 0.40, new Retangulo(5, 5, 2, 20));
        Deteccao carro = new Deteccao("car", 0.99, REGIAO);

        ResultadoAnalise resultado = personalizado.analisar(50, 50, REGIAO, () -> List.of(mala, carro));

        assertEquals(List.of(new ResultadoAnalise.Obstrucao(mala, 0.10)), resultado.obstrucoes());
    }

    @Test
    void coberturaMinimaZeroAindaExigeIntersecaoPositiva() {
        AnalisadorObstrucao personalizado = new AnalisadorObstrucao(
                new CriteriosObstrucao(0.50, 0, Set.of("car")));
        Deteccao carroTocandoABorda = new Deteccao("car", 0.92, new Retangulo(25, 5, 10, 10));
        Deteccao carroQueCobreUmPixel = new Deteccao("car", 0.92, new Retangulo(24, 24, 10, 10));

        ResultadoAnalise resultado = personalizado.analisar(50, 50, REGIAO,
                () -> List.of(carroTocandoABorda, carroQueCobreUmPixel));

        assertEquals(List.of(new ResultadoAnalise.Obstrucao(carroQueCobreUmPixel, 0.0025)), resultado.obstrucoes());
    }

    private ResultadoAnalise analisar(Deteccao... deteccoes) {
        return analisador.analisar(50, 50, REGIAO, () -> List.of(deteccoes));
    }
}

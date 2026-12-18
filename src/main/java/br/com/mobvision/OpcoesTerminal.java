package br.com.mobvision;

import br.com.mobvision.domain.CriteriosObstrucao;
import br.com.mobvision.domain.Retangulo;
import br.com.mobvision.infrastructure.AnaliseComYolo;
import br.com.mobvision.infrastructure.Yolo11Detector;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

record OpcoesTerminal(Path imagem, Retangulo regiao, Path modelo, Path saida, CriteriosObstrucao criterios) {
    private static final Set<String> OPCOES = Set.of(
            "--imagem", "--regiao", "--modelo", "--saida", "--confianca", "--cobertura", "--categorias");

    static OpcoesTerminal ler(String[] args) {
        Map<String, String> valores = new HashMap<>();
        for (int i = 0; i < args.length; i += 2) {
            String opcao = args[i];
            if (!OPCOES.contains(opcao)) {
                throw new IllegalArgumentException("Opção desconhecida: " + opcao);
            }
            if (i + 1 == args.length || args[i + 1].isBlank() || args[i + 1].startsWith("--")) {
                throw new IllegalArgumentException("Informe um valor para " + opcao + ".");
            }
            if (valores.putIfAbsent(opcao, args[i + 1]) != null) {
                throw new IllegalArgumentException("Informe " + opcao + " uma única vez.");
            }
        }

        Path imagem = Path.of(obrigatoria(valores, "--imagem"));
        Retangulo regiao = lerRegiao(obrigatoria(valores, "--regiao"));
        Path modelo = valores.containsKey("--modelo") ? Path.of(valores.get("--modelo")) : AnaliseComYolo.MODELO_PADRAO;
        String caminhoSaida = valores.get("--saida");
        Path saida = caminhoSaida == null ? null : Path.of(caminhoSaida);

        CriteriosObstrucao padrao = CriteriosObstrucao.padrao();
        var criterios = new CriteriosObstrucao(
                lerLimite(valores, "--confianca", padrao.confiancaMinima()),
                lerLimite(valores, "--cobertura", padrao.coberturaMinima()),
                lerCategorias(valores.get("--categorias"), padrao.categoriasRelevantes()));
        return new OpcoesTerminal(imagem, regiao, modelo, saida, criterios);
    }

    private static String obrigatoria(Map<String, String> valores, String opcao) {
        String valor = valores.get(opcao);
        if (valor == null) {
            throw new IllegalArgumentException("A opção " + opcao + " é obrigatória.");
        }
        return valor;
    }

    private static Retangulo lerRegiao(String valor) {
        String[] coordenadas = valor.split(",", -1);
        if (coordenadas.length != 4) {
            throw new IllegalArgumentException("Use --regiao x,y,largura,altura com quatro inteiros em pixels.");
        }
        try {
            return new Retangulo(Integer.parseInt(coordenadas[0].strip()), Integer.parseInt(coordenadas[1].strip()),
                    Integer.parseInt(coordenadas[2].strip()), Integer.parseInt(coordenadas[3].strip()));
        } catch (NumberFormatException falha) {
            throw new IllegalArgumentException("Use --regiao x,y,largura,altura com quatro inteiros em pixels.");
        }
    }

    private static double lerLimite(Map<String, String> valores, String opcao, double padrao) {
        if (!valores.containsKey(opcao)) {
            return padrao;
        }
        try {
            return Double.parseDouble(valores.get(opcao));
        } catch (NumberFormatException falha) {
            throw new IllegalArgumentException("Use um número entre 0 e 1 em " + opcao + ", com ponto decimal.");
        }
    }

    private static Set<String> lerCategorias(String valor, Set<String> padrao) {
        if (valor == null) {
            return padrao;
        }
        Set<String> categorias = Set.copyOf(Arrays.stream(valor.split(",", -1))
                .map(nome -> nome.strip().toLowerCase(Locale.ROOT)).toList());
        for (String categoria : categorias) {
            if (!Yolo11Detector.categoriasDisponiveis().contains(categoria)) {
                throw new IllegalArgumentException("Categoria COCO desconhecida: '" + categoria + "'.");
            }
        }
        return categorias;
    }
}

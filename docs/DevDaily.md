# Diário de desenvolvimento

## 17/12/2026 Etapa 1 · Fundação

- O projeto tinha configurações do IntelliJ. O terminal apontava para o Java 25 e não encontrava `javac` nem `mvn` no `PATH`. A busca pelos programas instalados encontrou o JDK 21.0.12.1 e o Maven 3.9.16 integrado ao IntelliJ. Atribuir `JAVA_HOME` ao invocar o Maven fez o build usar o JDK 21, sem mudar a configuração do terminal.
- O `pom.xml` define Java 21, UTF-8 e JUnit 5 no escopo de teste. A propriedade `release` descreve o alvo da compilação, e `JAVA_HOME` indica qual JDK inicia o Maven. São configurações com papéis diferentes.
- O `.gitignore` cobre a saída do build, arquivos locais do IntelliJ, pesos de modelos e imagens anotadas geradas em `examples/output/`. O README e os documentos da pasta `docs/` registram as regras iniciais, as escolhas técnicas e o caminho até o MVP.
- `mvn -o test` e `mvn -o clean verify` terminaram com `BUILD SUCCESS`, usando o cache local do Maven. O build encontrou zero testes e gerou um JAR com metadados, pois as classes Java entram na Etapa 2.
- Em uma cópia temporária do `pom.xml`, o Maven compilou um teste com `release 21` e o Surefire o executou no JDK 21. O resultado foi 1 teste executado, sem falhas. Essa verificação confirmou a configuração do JUnit antes de começar os testes de negócio.
- O Git está instalado. A pasta `.git` visível na sessão está vazia e montada em modo somente leitura. Isso impede iniciar ou usar um repositório convencional neste diretório pela sessão atual.
- O próximo passo é representar as regiões e detecções em Java, implementar a cobertura e validar as regras com testes JUnit. Essa etapa depende da autorização do autor.

## 17/12/2026 Etapa 2 · Núcleo de negócio

- O `Retangulo` passou a calcular a interseção e a dividir essa área pela área da rampa. Os testes verificaram sobreposição parcial, caixa maior que a região, bordas que só se tocam e áreas que excedem a capacidade de um `int`.
- O `AnalisadorObstrucao` valida se a região cabe na imagem e recebe as detecções por uma interface Java. Isso permitiu simular uma lista vazia, que resulta em `LIVRE`, e uma falha de detecção, que resulta em `INDETERMINADO` com um motivo.
- Os critérios padrão são 50% de confiança e 20% de cobertura, com as cinco categorias de veículos do COCO. Os testes verificam os valores exatos nos limites, os critérios personalizados e a necessidade de haver interseção de área positiva quando a cobertura mínima é zero.
- `mvn test` terminou com `BUILD SUCCESS` no JDK 21.0.12.1 e no Maven 3.9.16. O Surefire executou 32 casos, com zero falhas, erros ou testes ignorados.
- Após autorização, o próximo passo é preparar o modelo em ONNX, verificar seus tensores e conectar o detector real ao núcleo.

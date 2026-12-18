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

## 17/12/2026 Etapa 3 · Integração com YOLO11n

- O núcleo da Etapa 2 foi enviado para a `main` do repositório privado no GitHub.
- Os pesos oficiais do YOLO11n foram exportados com Ultralytics 8.3.228, PyTorch 2.7.1 CPU e ONNX 1.19.1, em opset 17. Uma sessão do ONNX Runtime confirmou os tensores FP32 `images [1, 3, 640, 640]` e `output0 [1, 84, 8400]`. A distribuição Java reportou apenas o provedor `CPU`.
- O OpenCV preparou a imagem sem deformá-la. Os testes de transformação mostraram que, ao voltar para a imagem original, é preciso descontar as margens e usar as dimensões efetivas após o arredondamento. O teste de pós-processamento também verificou que a NMS mantém a caixa mais confiante quando há duplicatas da mesma classe.
- Na foto licenciada de 4032 × 3024 px, o teste real detectou `bus` com 91,46% de confiança. A caixa em pixels foi `(2, 626, 2412, 1561)`, compatível com a referência visual. Uma região de teste escolhida dentro da caixa teve 100% de cobertura e produziu `POSSIVEL_OBSTRUCAO`. A região foi definida para verificar o fluxo técnico.
- `mvn test` passou com 37 casos. `mvn -Pmodelo-real verify` passou com os mesmos 37 casos unitários e um teste real em CPU. O modelo e a foto de validação ficam ignorados pelo Git.
- Após autorização, a próxima etapa vai adicionar os argumentos do terminal, mensagens de resultado e saída com anotações sob solicitação.

## 17/12/2026 Etapa 4 · Execução pelo terminal

- A integração da Etapa 3 foi enviada para a `main` do repositório privado no GitHub.
- O Maven passou a gerar um JAR executável e a copiar as bibliotecas de execução para `target/lib`. A pessoa informa a imagem e a região pela linha de comando, com opções para alterar limites e categorias.
- O resultado passou a disponibilizar as detecções e os objetos sinalizados em uma única análise. A cópia anotada usa caixas e rótulos e só é criada quando a pessoa informa `--saida`.
- Com a foto real do ônibus, a região `(600, 1200, 900, 600)` produziu `POSSIVEL_OBSTRUCAO`, com 91,46% de confiança e 100% de cobertura. Uma região deslocada para `(3200, 2600, 700, 350)` produziu `LIVRE`. A execução sem `--saida` deixou o diretório de teste sem imagens novas.
- A validação releu o PNG gerado, confirmou os 4032 × 3024 px originais e conferiu as marcações nas coordenadas esperadas. Tentativas de gravar sobre a foto original ou sobre o PNG já criado retornaram código `3` e preservaram os arquivos. Região fora da imagem, imagem ausente ou inválida e modelo ausente retornaram `INDETERMINADO` com código `2`.
- `mvn test` passou com 42 casos. `mvn -Pmodelo-real verify` passou com os mesmos 42 casos unitários e um teste real em CPU.
- Após autorização, a próxima etapa vai revisar o projeto para o GitHub e preparar uma demonstração com uma foto adequada de rampa.

## 17/12/2026 Etapa 5 · Revisão e demonstração

- A execução pelo terminal foi enviada para a `main` do repositório privado no GitHub.
- A revisão conferiu o empacotamento, os testes, o `.gitignore` e a árvore de dependências Maven. O JAR usa ONNX Runtime 1.24.3 e OpenCV do OpenPnP 4.9.0-0 na execução. O JUnit Jupiter 5.14.5 e suas dependências ficam no escopo de teste. As licenças estão registradas nas decisões técnicas e no guia do modelo. A escolha da licença do código depende do autor antes da publicação pública.
- A foto CC0 de Ezekielf foi selecionada porque a rampa está em primeiro plano e há veículos ao fundo. O exemplo foi redimensionado, teve seus metadados removidos e recebeu máscaras nas placas visíveis antes da análise. [Foto original no Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Sidewalk_ramp_to_flush_curb_with_flat_tactile_paving_in_Winooski_VT.jpg) · [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/deed.pt-br)
- Na primeira imagem anotada, os rótulos dos carros ficaram sobrepostos no topo. O desenho passou a reservar o espaço dos rótulos já aplicados. A segunda execução na versão preparada mostrou dois carros fora da região `(215, 192, 1000, 325)` e retornou `LIVRE`. O README apresenta as duas versões da foto e o comando de reprodução.
- Uma cópia limpa do código compilou com o JDK 21 e executou os 42 casos unitários e o teste de inferência com o ônibus. A demonstração da rampa foi gerada com o JAR produzido nessa revisão.
- Depois de autorização, a Etapa 6 poderá avaliar a seleção visual da região ou o processamento de vídeo.

## 17/12/2026 Etapa 6 · Seleção visual da região

- A correção dos rótulos e a demonstração foram enviadas para a `main` do repositório privado no GitHub.
- Foi adicionado um seletor em JavaFX com abertura de foto, seleção por arraste, ajustes em campos editáveis e cópia do argumento `--regiao`. O seletor reaproveita a leitura de imagens do terminal e guarda o retângulo em pixels da foto para preservar a região ao redimensionar a janela.
- A janela foi testada em um monitor virtual Xvfb após a primeira tentativa encontrar indisponibilidade do socket X11 no ambiente restrito. Com a foto real de Winooski, o arraste e a cópia produziram `--regiao 215,193,1001,325`. O terminal aceitou esse argumento e retornou `LIVRE`, com dois carros detectados ao fundo.
- O ajuste pelo teclado produziu `--regiao 215,192,1000,325`, igual ao roteiro da demonstração. A cópia manteve esse valor após redimensionar a janela de 1160 × 720 para 970 × 650. Uma largura que excedia a foto foi rejeitada com uma mensagem e sem gerar um novo argumento.
- `mvn test` passou com 47 casos unitários. `mvn -Pmodelo-real verify` passou com os mesmos 47 casos e um teste de inferência real em CPU.

## 17/12/2026 Etapa 6 · Análise na janela

- O seletor de região foi enviado para a `main` do repositório privado no GitHub.
- O botão **Analisar região** passou a executar a inferência em segundo plano com uma cópia da foto em memória. O terminal e o JavaFX usam o mesmo fluxo de análise. A janela mostra o estado, as detecções e as possíveis obstruções. Editar as coordenadas remove o resultado anterior.
- No teste gráfico com Winooski, a janela mostrou o progresso e retornou `LIVRE`. As duas caixas de carro ficaram fora da região `(215, 192, 1000, 325)`. O terminal devolveu o mesmo estado com as mesmas coordenadas.
- Em um diretório de teste sem o ONNX, o JavaFX retornou `INDETERMINADO` e informou o caminho esperado. Com o modelo disponível, uma nova análise na mesma janela voltou a retornar `LIVRE`.
- `mvn test` passou com 47 casos unitários. `mvn -Pmodelo-real verify` também passou com dois testes de inferência em CPU, incluindo a análise da cópia de Winooski depois de fechar a imagem da qual ela veio.

## 17/12/2026 Etapa 6 · Exportação pela janela

- A análise no JavaFX foi enviada para a `main` do repositório privado no GitHub.
- O botão **Salvar imagem anotada…** passou a aparecer após uma análise válida. Confirmar um destino inicia a gravação em segundo plano com o resultado que já estava na janela. A ação é removida quando a região é editada.
- Com Winooski, a análise retornou `LIVRE` e apresentou dois carros fora da região. A análise e o cancelamento do diálogo deixaram o diretório sem uma nova imagem. Após confirmar a gravação, a janela gerou um PNG de 1360 × 1024 px idêntico ao exportado pelo terminal. O JPEG da janela coincidiu com a imagem anotada do README. A foto de entrada permaneceu intacta.
- `mvn test` passou com 47 casos unitários. `mvn -Pmodelo-real verify` passou com três testes de integração em CPU, incluindo a verificação das dimensões, da marcação da região e da proteção contra sobrescrita.

## 18/12/2026 Etapa 6 · Análise de vídeo local

- O OpenCV do projeto reportou ausência dos módulos FFmpeg e GStreamer no binário Linux. A leitura dos vídeos passou a usar o executável FFmpeg em um processo separado, com os quadros transmitidos em memória.
- O JavaFX passou a abrir um vídeo local, mostrar o quadro inicial, aplicar a região escolhida às amostras e mostrar o progresso. Uma única sessão ONNX é usada por vídeo. Uma segunda execução pôde ser cancelada pela janela, que liberou os controles ao encerrar.
- O clipe de 18,885 s e 1920 × 1080 px foi validado com FFmpeg 6.1.1. Na região `(690, 660, 435, 330)`, o JavaFX e o teste de integração analisaram 19 quadros e sinalizaram 15. O primeiro foi aos 3 s, com a caixa do próprio ônibus cobrindo 88,48% da região. O vídeo mostra a operação da rampa de embarque e a sinalização descreve a sobreposição na imagem. [Vídeo de Evan0512 no Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Exposed_SF_MUNI_bus_wheelchair_ramp_going_in.webm) · [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)
- O build passou com 47 testes unitários e cinco de integração, incluindo a análise do vídeo e o cancelamento entre amostras. O arquivo de vídeo ficou fora do Git.

## 18/12/2026 Etapa 6 · Exportação do vídeo pela janela

- A análise passou a guardar as detecções de cada segundo. A exportação usa esses dados para desenhar a região, as caixas e os rótulos com FFmpeg, em segundo plano. Isso preserva o movimento do vídeo com uma inferência por amostra.
- Na primeira verificação, o contorno ASS ficava do lado de fora da borda do retângulo. As marcações passaram a ser desenhadas para dentro da região ou da caixa, de modo a aparecerem também quando encostam nos limites do quadro.
- Na janela, com o mesmo clipe e a região `(690, 660, 435, 330)`, a análise sinalizou 15 das 19 amostras. Cancelar o diálogo e cancelar durante a codificação deixaram a pasta sem MP4. A opção de salvar continuou disponível, e a nova tentativa criou o vídeo no destino confirmado. A cópia de entrada preservou o mesmo hash da origem.
- O FFprobe confirmou 564 quadros, 1920 × 1080 px, duração de 18,885 s e áudio estéreo no MP4. A comparação entre quadros antes e depois de 3 s confirmou a troca do rótulo de amostra e o aparecimento do contorno sinalizado. O vídeo de teste e sua saída ficaram em uma pasta local temporária. [Vídeo de Evan0512 no Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Exposed_SF_MUNI_bus_wheelchair_ramp_going_in.webm) · [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)
- `mvn test` passou com 47 casos unitários. O perfil `modelo-real` passou com cinco testes de integração, incluindo a marcação da região no MP4 e a proteção contra sobrescrita.

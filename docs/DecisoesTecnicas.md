# Decisões técnicas

## 01 — Um projeto Maven com Java 21

**Problema.** Precisamos compilar e testar pelo terminal e pelo IntelliJ usando a mesma configuração.

**Alternativas.** Configurar cada ambiente manualmente, usar Gradle ou usar um único `pom.xml` Maven.

**Decisão.** Usar Maven em um único módulo, com `release` 21 e arquivos em UTF-8. `release` indica ao compilador quais recursos da linguagem e APIs do Java podem ser usados. O Maven Compiler Plugin 3.15.0 e o Surefire 3.5.6 têm versões explícitas. O JUnit Jupiter 5.14.5 fica no escopo `test`, que o disponibiliza para os testes. As classes da aplicação usarão `src/main/java` e os testes usarão `src/test/java` quando houver arquivos para esses diretórios. [Maven Compiler Plugin](https://maven.apache.org/plugins-archives/maven-compiler-plugin-3.15.0/examples/set-compiler-release.html) · [JUnit 5](https://docs.junit.org/5.14.5/overview.html) · [Surefire](https://maven.apache.org/surefire-archives/surefire-3.5.6/maven-surefire-plugin/examples/junit-platform.html)

**Vantagens e limites.** O `pom.xml` reúne a configuração e segue as convenções do Maven. Usaremos o JDK 21 e o Maven disponíveis no IntelliJ. Quem usar o terminal precisa disponibilizar o Maven e selecionar o JDK apropriado. Maven e seus plugins consultados usam Apache 2.0 e o JUnit 5 usa EPL 2.0. [Licença do Maven](https://maven.apache.org/ref/3.9.16/licenses.html) · [Metadados do JUnit Jupiter 5.14.5](https://mvnrepository.com/artifact/org.junit.jupiter/junit-jupiter/5.14.5)

## 02 — Regras de negócio em Java puro

**Problema.** Precisamos verificar a regra de obstrução em situações controladas, inclusive quando a inferência falha.

**Alternativas.** Colocar as regras diretamente na integração do YOLO ou fazer o núcleo receber detecções por uma interface simples.

**Decisão.** O `AnalisadorObstrucao` recebe as dimensões da imagem, a região da rampa e um `DetectorDeObjetos` associado à imagem em análise. A interface tem um método, `detectar()`, que devolve a lista de detecções ou sinaliza uma falha. Na integração, o chamador poderá associar o detector à imagem já carregada. Isso permite validar a região antes de executar o modelo e reaproveitar a mesma imagem. Nos testes, uma função simples pode devolver uma lista ou simular uma falha.

**Representação.** `Retangulo`, `Deteccao` e `CriteriosObstrucao` são `record`s. Um `record` gera os acessores e a comparação por valor, e o construtor pode validar os dados. As coordenadas são inteiros em pixels. As somas das bordas e o cálculo da área usam `long` para evitar estouro nos cálculos com dimensões grandes. O `ResultadoAnalise` guarda os objetos sinalizados com sua cobertura ou o motivo de uma falha.

**Vantagens e limites.** Podemos testar um caso com exatamente 20% de cobertura e outro com 19% sem depender de uma foto ou de bibliotecas nativas. Os testes de integração vão verificar a leitura da imagem, a inferência e a conversão das coordenadas em conjunto.

## 03 — YOLO11n, ONNX Runtime e OpenCV

**Problema.** O projeto precisa detectar objetos em fotos localmente na CPU e manter o fluxo da aplicação em Java.

**Alternativas.** Executar o YOLO por um processo Python ou exportar o modelo para ONNX e usar um executor com API Java.

**Decisão.** Usar o YOLO11n treinado no COCO e exportado em ONNX, com entrada fixa de 640 × 640 e saída bruta. A integração usa o ONNX Runtime CPU 1.24.3 e o OpenCV 4.9.0 distribuído pelo OpenPnP. O pacote OpenPnP fornece a API Java e a biblioteca nativa no Maven. O adaptador confere as formas reais dos tensores e as categorias do modelo ao abrir a sessão. A exportação está descrita no [guia do modelo](../models/README.md).

**Vantagens e limites.** Os binários foram validados no Linux Mint x86-64 e no JDK 21. A validação cobre a exportação de detecção descrita no guia. O ONNX Runtime usa MIT, o OpenCV 4.9.0 usa Apache 2.0 e o empacotamento do OpenPnP declara BSD. A Ultralytics oferece o YOLO11 sob AGPL-3.0 ou licença Enterprise. O código-fonte do MobVision adota a AGPL-3.0-only. Os arquivos de imagem e o modelo seguem as condições de suas respectivas fontes. [Licença do código](../LICENSE) [ONNX Runtime para Java](https://onnxruntime.ai/docs/get-started/with-java.html) · [Licença do ONNX Runtime](https://github.com/microsoft/onnxruntime/blob/main/LICENSE) · [Licença do OpenCV](https://opencv.org/license/) · [OpenPnP no Maven Central](https://central.sonatype.com/artifact/org.openpnp/opencv/4.9.0-0) · [Licenciamento Ultralytics](https://www.ultralytics.com/license)

## 04 — Foto estática, região manual e terminal

**Problema.** Precisamos demonstrar e verificar a análise espacial com poucas variáveis.

**Alternativas.** Processar vídeo, reconhecer rampas automaticamente ou começar com uma foto e uma região informada manualmente. Para a interface, consideramos uma aplicação web com Spring Boot e um programa de terminal.

**Decisão.** Usar uma imagem por análise, uma região retangular em pixels e execução pelo terminal. A imagem original é processada localmente e a saída anotada só é gravada com `--saida`.

**Vantagens e limites.** A mesma foto e as mesmas coordenadas permitem repetir a análise. A região precisa ser informada para cada imagem, e a perspectiva pode limitar a relação entre a cobertura na foto e o que ocorre no local. O terminal é suficiente para verificar o fluxo sem manter um servidor.

## 05 — Escala, margens e caixas duplicadas

**Problema.** O modelo usa uma entrada quadrada e pode sugerir várias caixas para um mesmo objeto.

**Alternativas.** Esticar a foto para um quadrado ou manter a proporção e adicionar margens. Para as caixas duplicadas, incorporar a supressão à exportação ou aplicar a supressão no Java.

**Decisão.** Redimensionar a foto mantendo a proporção e preencher o restante com margens cinzas (*letterbox*). Para recuperar a caixa original, o adaptador desconta a margem e divide pela escala aplicada em cada eixo, considerando o arredondamento do redimensionamento. Em seguida, recorta a caixa aos limites da foto decodificada. A supressão de máximos (NMS) compara caixas da mesma classe no espaço do modelo e descarta duplicatas com IoU acima de 0,45, preservando a de maior confiança.

**Vantagens e limites.** A geometria da imagem é preservada e a mesma confiança mínima pode ser usada pelo detector e pelo núcleo. O IoU da NMS mede a semelhança entre duas caixas de detecção. A cobertura da rampa continua sendo a fração da área monitorada. Os testes unitários validam a transformação e a NMS sem carregar o modelo. O perfil Maven `modelo-real` testa uma foto licenciada com o modelo real e verifica a posição da caixa contra uma referência visual.

## 06 — Comando de terminal e cópia anotada

**Problema.** Precisamos executar a mesma análise com regiões diferentes e permitir que a pessoa inspecione as caixas na imagem.

**Alternativas.** Executar só pela IDE, usar um comando Maven que monte o classpath a cada análise ou gerar um JAR executável com as bibliotecas separadas. Para a imagem processada, consideramos salvar automaticamente ou exigir um caminho de saída.

**Decisão.** `mvn package` configura a classe `Main` no manifesto do JAR e reúne as dependências em `target/lib`. `OpcoesTerminal` lê a região e os critérios. O núcleo devolve a lista de detecções e os objetos sinalizados em uma única análise para o terminal e a anotação compartilharem os mesmos dados. Quando recebe `--saida`, o OpenCV desenha em uma cópia e a grava em um arquivo novo. O código de saída distingue falha de análise de falha na gravação. [Maven Dependency Plugin](https://maven.apache.org/plugins-archives/maven-dependency-plugin-3.9.0/copy-dependencies-mojo.html) · [OpenCV 4.9 para Java](https://docs.opencv.org/4.9.0/javadoc/org/opencv/imgcodecs/Imgcodecs.html)

**Vantagens e limites.** A execução usa `java -jar` sem depender do IntelliJ ou de um framework de terminal. O JAR precisa ficar junto à pasta `lib`. As caixas e a região são identificadas com rótulos e contornos. A saída aceita PNG e JPEG e exige um caminho novo.

## 07 — Demonstração com uma rampa real

**Problema.** A demonstração precisa ser reproduzível, ter uma rampa visível e permitir o compartilhamento da foto e da versão anotada.

**Alternativas.** Reutilizar a foto do ônibus usada no teste técnico ou adotar uma foto licenciada de uma rampa e manter o exemplo do ônibus para o teste de inferência.

**Decisão.** Usar a foto CC0 de Winooski com a rampa em primeiro plano. O exemplo inclui a cópia da foto em 1360 × 1024 px, sem metadados da câmera e com as placas visíveis mascaradas. A versão anotada vem da execução do próprio MobVision. O desenho reserva espaço para os rótulos e dá prioridade ao da região e aos dos objetos sinalizados. [Foto original de Ezekielf](https://commons.wikimedia.org/wiki/File:Sidewalk_ramp_to_flush_curb_with_flat_tactile_paving_in_Winooski_VT.jpg) · [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/deed.pt-br)

**Vantagens e limites.** O exemplo mostra por que a área monitorada importa mesmo com veículos visíveis. O teste do ônibus exercita separadamente o caminho que sinaliza uma possível obstrução. Em imagens com muitos objetos próximos, o espaço disponível pode limitar quantos rótulos cabem sem sobreposição.

## 08 — Seleção visual da região com JavaFX

**Problema.** Informar quatro números pelo terminal exige medir a região da rampa antes de analisar a foto.

**Alternativas.** Pedir a medição em um programa externo ou oferecer um seletor no próprio projeto. Na janela, consideramos guardar a posição do retângulo na tela e convertê-la ao copiar, ou guardar o retângulo diretamente em pixels da foto.

**Decisão.** O seletor em JavaFX abre a imagem pelo mesmo leitor OpenCV do terminal. Assim, a prévia e a análise usam as mesmas dimensões e orientação após a decodificação. A foto cabe no painel mantendo a proporção e pode ganhar margens em dois lados. Ao terminar o arraste, o seletor desconta as margens, divide pela escala e arredonda as bordas para incluir os pixels parcialmente selecionados. O retângulo fica armazenado em pixels da foto e é redesenhado quando a janela muda de tamanho. [API JavaFX 21](https://openjfx.io/javadoc/21/)

**Vantagens e limites.** Os quatro campos permitem ajustar a região pelo teclado e o botão de cópia entrega o `--regiao` ao comando existente. A geometria pode ser testada sem abrir uma janela. O seletor usa `org.openjfx:javafx-controls` 21.0.13 do OpenJFX, sob GPLv2 com a Classpath Exception. A execução foi validada no Linux com GTK 3. [Projeto OpenJFX](https://github.com/openjdk/jfx) · [Notas do OpenJFX 21](https://gluonhq.com/products/javafx/openjfx-21-release-notes/)

## 09 — Análise em segundo plano no JavaFX

**Problema.** A inferência deve usar a mesma foto e região que aparecem na janela. Abrir o modelo e executá-lo na linha de execução dos eventos do JavaFX pode congelar a interface.

**Alternativas.** Chamar o comando de terminal em outro processo, montar um fluxo de análise só para a janela ou compartilhar a análise do terminal em uma `Task` do JavaFX.

**Decisão.** A classe `AnaliseComYolo` liga o detector ao núcleo e atende ao terminal e à janela. A janela captura o retângulo e uma cópia da imagem decodificada em memória no clique de análise. `Task` roda esse trabalho em segundo plano e entrega o resultado para a janela. Enquanto a tarefa está ativa, os controles de edição ficam indisponíveis e a janela mostra progresso. Uma mudança posterior de foto ou das coordenadas limpa o resultado exibido. [JavaFX Task](https://openjfx.io/javadoc/21/javafx.graphics/javafx/concurrent/Task.html)

**Vantagens e limites.** O fluxo reutiliza as regras existentes e a cópia garante que os pixels analisados correspondam à prévia, mesmo se o arquivo mudar em disco. A cópia é liberada pela tarefa ao terminar. A janela usa o modelo e os critérios padrão, enquanto o terminal oferece parâmetros para configurações diferentes.

## 10 — Gravação da imagem anotada pela janela

**Problema.** A pessoa precisa guardar o resultado visual quando quiser, preservando a foto aberta e as dimensões originais.

**Alternativas.** Fazer uma captura da prévia ou usar o anotador que já gera o arquivo pelo terminal.

**Decisão.** Após uma análise válida, a janela oferece **Salvar imagem anotada…**. O `FileChooser` pede o destino e uma tarefa em segundo plano só é iniciada depois da confirmação. A tarefa recebe uma cópia da foto, a região e o resultado já calculado. Ela chama o mesmo `AnotadorOpenCv` do terminal, que escreve em PNG ou JPEG em um caminho novo. [JavaFX FileChooser](https://openjfx.io/javadoc/21/javafx.graphics/javafx/stage/FileChooser.html#showSaveDialog(javafx.stage.Window))

**Vantagens e limites.** O arquivo usa a resolução da foto e as detecções da análise concluída. Editar a região remove a opção de salvar até a próxima análise. Se a escrita falhar, a janela informa o problema e mantém a análise disponível para uma nova tentativa.

## 11 — Análise de vídeo local por amostragem

**Problema.** Precisamos aplicar a região nos pixels de vários quadros. O binário OpenCV já usado pelo projeto foi compilado sem FFmpeg e GStreamer, o que limita a leitura de formatos comuns por `VideoCapture`.

**Alternativas.** Trocar o binário OpenCV, adicionar outra biblioteca com decodificadores nativos ou chamar o FFmpeg do sistema. Também consideramos inferência em todos os quadros ou em intervalos regulares.

**Decisão.** Usar o executável FFmpeg do sistema e receber os quadros pela saída padrão em memória. `AnaliseVideo` reusa uma sessão ONNX do início ao fim, com uma amostra por segundo. O primeiro quadro serve de prévia. Ao concluir, a janela exibe o primeiro quadro sinalizado ou, se todos estiverem livres, o quadro inicial. A análise roda em segundo plano e pode ser cancelada entre amostras. [Documentação do FFmpeg](https://ffmpeg.org/ffmpeg.html) · [Filtro de amostragem](https://ffmpeg.org/ffmpeg-filters.html#fps)

**Vantagens e limites.** A leitura de vídeo não adiciona dependências Maven nem gera arquivos de quadros. O FFmpeg é instalado separadamente e sua licença depende da compilação distribuída. A região permanece fixa, então movimentos da câmera ou da rampa podem alterar o que o retângulo representa. Uma amostra por segundo reduz o número de inferências e pode perder eventos breves. [Licenciamento do FFmpeg](https://ffmpeg.org/legal.html)

## 12 — Exportação do vídeo anotado sob solicitação

**Problema.** A janela mostra um quadro representativo da análise. Uma cópia em vídeo precisa manter o movimento e permitir conferir em que amostra cada caixa apareceu.

**Alternativas.** Montar um MP4 só com os quadros analisados, repetir a inferência para todos os quadros ou usar os resultados que a análise já produziu para anotar o vídeo na cadência original.

**Decisão.** Guardar em memória as detecções de cada amostra e o retângulo da rampa. Ao confirmar um destino, uma `Task` gera anotações ASS com tempos de início e fim. O FFmpeg desenha essas marcações sobre os quadros e codifica um MP4 em H.264 com a primeira faixa de áudio em AAC, quando presente. O FFprobe permite alinhar os segundos da análise, que começam no primeiro quadro do vídeo, com a linha do tempo compartilhada com o áudio. A gravação usa um arquivo temporário e só cria a cópia no destino após a codificação. [Filtro `ass` do FFmpeg](https://ffmpeg.org/ffmpeg-filters.html#ass) · [Documentação do FFprobe](https://ffmpeg.org/ffprobe.html)

**Vantagens e limites.** A exportação aproveita os resultados da análise e libera a interface para mostrar o andamento e aceitar cancelamento. As caixas representam a última amostra e ficam fixas até a próxima. O vídeo é recodificado, e dimensões ímpares recebem até um pixel de preenchimento na borda para o formato de saída. Enquanto grava, o programa usa espaço em disco para o vídeo temporário. Os executáveis e codificadores são fornecidos pela instalação local do FFmpeg.

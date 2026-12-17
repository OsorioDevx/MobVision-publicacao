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

**Vantagens e limites.** Os binários foram validados no Linux Mint x86-64 e no JDK 21. A validação cobre a exportação de detecção descrita no guia. O ONNX Runtime usa MIT, o OpenCV 4.9.0 usa Apache 2.0 e o empacotamento do OpenPnP declara BSD. A Ultralytics oferece o YOLO11 sob AGPL-3.0 ou licença Enterprise. A licença do MobVision será decidida com o autor antes da publicação. [ONNX Runtime para Java](https://onnxruntime.ai/docs/get-started/with-java.html) · [Licença do ONNX Runtime](https://github.com/microsoft/onnxruntime/blob/main/LICENSE) · [Licença do OpenCV](https://opencv.org/license/) · [OpenPnP no Maven Central](https://central.sonatype.com/artifact/org.openpnp/opencv/4.9.0-0) · [Licenciamento Ultralytics](https://www.ultralytics.com/license)

## 04 — Foto estática, região manual e terminal

**Problema.** Precisamos demonstrar e verificar a análise espacial com poucas variáveis.

**Alternativas.** Processar vídeo, reconhecer rampas automaticamente ou começar com uma foto e uma região informada manualmente. Para a interface, consideramos uma aplicação web com Spring Boot e um programa de terminal.

**Decisão proposta.** Usar uma imagem por análise, uma região retangular em pixels e execução pelo terminal. A imagem original é processada localmente e uma saída anotada só será gravada quando solicitada.

**Vantagens e limites.** A mesma foto e as mesmas coordenadas permitem repetir a análise. A região precisa ser informada para cada imagem, e a perspectiva pode limitar a relação entre a cobertura na foto e o que ocorre no local. O terminal é suficiente para verificar o fluxo sem manter um servidor.

## 05 — Escala, margens e caixas duplicadas

**Problema.** O modelo usa uma entrada quadrada e pode sugerir várias caixas para um mesmo objeto.

**Alternativas.** Esticar a foto para um quadrado ou manter a proporção e adicionar margens. Para as caixas duplicadas, incorporar a supressão à exportação ou aplicar a supressão no Java.

**Decisão.** Redimensionar a foto mantendo a proporção e preencher o restante com margens cinzas (*letterbox*). Para recuperar a caixa original, o adaptador desconta a margem e divide pela escala aplicada em cada eixo, considerando o arredondamento do redimensionamento. Em seguida, recorta a caixa aos limites da foto decodificada. A supressão de máximos (NMS) compara caixas da mesma classe no espaço do modelo e descarta duplicatas com IoU acima de 0,45, preservando a de maior confiança.

**Vantagens e limites.** A geometria da imagem é preservada e a mesma confiança mínima pode ser usada pelo detector e pelo núcleo. O IoU da NMS mede a semelhança entre duas caixas de detecção. A cobertura da rampa continua sendo a fração da área monitorada. Os testes unitários validam a transformação e a NMS sem carregar o modelo. O perfil Maven `modelo-real` testa uma foto licenciada com o modelo real e verifica a posição da caixa contra uma referência visual.

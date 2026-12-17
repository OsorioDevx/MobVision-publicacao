# MobVision

> Tecnologia que enxerga obstáculos. Inclusão que abre caminhos.

Uma rampa ajuda a tornar a cidade mais acessível. Um veículo parado sobre ela pode interromper o caminho. O MobVision nasce para explorar como a visão computacional pode sinalizar esse tipo de situação em uma foto.

**Estado do projeto** · Análise local de imagens no terminal, com YOLO11n em CPU e imagem anotada sob solicitação.

## Como vai funcionar

O OpenCV prepara a foto e o ONNX Runtime executa o YOLO11n na CPU. O adaptador converte as posições detectadas para pixels da imagem original. Em seguida, o código Java compara as caixas com o retângulo monitorado e aplica as regras de confiança, categoria e cobertura. Você configura esse retângulo no terminal. Se pedir a saída anotada, o OpenCV grava uma cópia com contornos e rótulos.

```mermaid
flowchart LR
    Foto[Foto] --> OpenCV[OpenCV prepara a imagem]
    OpenCV --> YOLO[ONNX Runtime executa o YOLO]
    YOLO --> Java[Java avalia as detecções]
    Rampa[Região da rampa] --> Java
    Java --> Terminal[Resultado no terminal]
    Java --> Imagem[Imagem anotada sob solicitação]
```

## Como rodar os testes

Use um **JDK 21** e **Maven 3.9.16**, versão usada para validar esta etapa. Rode os comandos abaixo na raiz do projeto.

```bash
mvn --version
mvn test
mvn verify
```

`mvn --version` mostra qual JDK o Maven está usando. `mvn test` executa os testes de geometria e de análise. Eles fornecem detecções simuladas, como um carro com 92% de confiança cuja caixa cobre 35% da região. Por isso, podem rodar sem fotos, modelo ou bibliotecas nativas. `mvn verify` também empacota o código.

No IntelliJ IDEA, abra o `pom.xml` como projeto Maven, selecione o JDK 21 como SDK do projeto e use esse mesmo JDK no executor do Maven. O Maven integrado ao IntelliJ também pode executar os objetivos `test` e `verify` quando o terminal ainda está sem `mvn` no `PATH`.

## Como analisar uma foto

Exporte o modelo seguindo o [guia do YOLO11n](models/README.md). O exemplo abaixo usa a mesma foto licenciada da validação em CPU.

```bash
mkdir -p target/integracao
curl --fail --location --user-agent 'MobVision educational image validation/1.0' \
  --output target/integracao/onibus.jpg \
  https://upload.wikimedia.org/wikipedia/commons/3/37/Moving_Bus_on_the_Road.jpg
mvn package
java -jar target/mobvision-0.1.0-SNAPSHOT.jar \
  --imagem target/integracao/onibus.jpg \
  --regiao 600,1200,900,600 \
  --saida examples/output/onibus-anotado.png
```

`--regiao` recebe `x,y,largura,altura` em pixels da imagem decodificada. A origem é o canto superior esquerdo. Sem `--saida`, o programa apresenta somente o resultado no terminal. Para gerar uma imagem anotada, escolha um novo caminho em PNG ou JPEG. Mantenha a pasta `target/lib` junto ao JAR, pois ela contém as bibliotecas de execução.

`--ajuda` lista as opções. `--modelo` troca o caminho do ONNX, `--confianca` e `--cobertura` ajustam os limites entre 0 e 1 com ponto decimal, e `--categorias` aceita os rótulos COCO em inglês, separados por vírgulas.

Na validação, o YOLO11n detectou um ônibus com **91,46%** de confiança e **100%** de cobertura da região escolhida. A saída foi `POSSIVEL_OBSTRUCAO` e a imagem anotada manteve os **4032 × 3024 px** da foto. O retângulo foi posicionado sobre o ônibus para testar o cálculo. A demonstração com uma foto de rampa fica para a preparação do GitHub. [Moving Bus on the Road, de Soni Kanago](https://commons.wikimedia.org/wiki/File:Moving_Bus_on_the_Road.jpg) · [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)

Para repetir o teste automatizado com o modelo e a foto baixada, rode `mvn -Pmodelo-real verify`. O teste compara a caixa devolvida pelo modelo com a posição do ônibus marcada visualmente na imagem original.

O programa retorna código `0` após uma análise válida, `2` para `INDETERMINADO` e `3` quando a análise termina, mas a cópia anotada não pode ser salva.

## Privacidade e limites

O MobVision é uma prova de conceito educacional para sinalizar possíveis obstruções. Uma caixa pode cobrir parte da rampa na foto mesmo quando o objeto está atrás dela. Perspectiva, iluminação e objetos ocultos podem provocar falsos positivos e falsos negativos. O estado `LIVRE` significa que a análise válida não encontrou uma possível obstrução. Avaliar a acessibilidade física ou uma infração de trânsito exige outras informações.

O programa analisa fotos localmente, sem reconhecimento facial, leitura de placas ou identificação individual. A aplicação só grava uma saída anotada quando solicitada. Use imagens próprias, autorizadas ou adequadamente licenciadas e anonimize dados pessoais antes de publicar exemplos. Uma foto pode conter dados pessoais mesmo quando o software só detecta objetos. As obrigações aplicáveis dependem do contexto, conforme a [Lei Geral de Proteção de Dados Pessoais](https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709.htm).

## Acompanhe o desenvolvimento

- [Regras de negócio](docs/RegrasNegocios.md)
- [Decisões técnicas](docs/DecisoesTecnicas.md)
- [Diário de desenvolvimento](docs/DevDaily.md)
- [Modelo e exportação ONNX](models/README.md)

Fundação Maven → Núcleo de negócio → Integração com YOLO → Terminal e imagens anotadas → Demonstração para o GitHub.

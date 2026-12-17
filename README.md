# MobVision

> Tecnologia que enxerga obstáculos. Inclusão que abre caminhos.

Uma rampa ajuda a tornar a cidade mais acessível. Um veículo parado sobre ela pode interromper o caminho. O MobVision nasce para explorar como a visão computacional pode sinalizar esse tipo de situação em uma foto.

**Estado do projeto** · O núcleo já analisa detecções reais do YOLO11n em CPU. A interface de terminal e a imagem anotada entram na próxima etapa.

## Como vai funcionar

O OpenCV prepara a foto e o ONNX Runtime executa o YOLO11n na CPU. O adaptador converte as posições detectadas para pixels da imagem original. Em seguida, o código Java compara as caixas com o retângulo monitorado e aplica as regras de confiança, categoria e cobertura. A próxima etapa vai permitir configurar esse retângulo no terminal e salvar uma imagem anotada quando solicitada.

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

### Inferência real em CPU

Exporte o modelo seguindo o [guia do YOLO11n](models/README.md). Depois, baixe a foto usada no teste e ative o perfil `modelo-real`.

```bash
mkdir -p target/integracao
curl --fail --location --user-agent 'MobVision educational image validation/1.0' \
  --output target/integracao/onibus.jpg \
  https://upload.wikimedia.org/wikipedia/commons/3/37/Moving_Bus_on_the_Road.jpg
mvn -Pmodelo-real verify
```

Na validação em CPU, o YOLO11n detectou um ônibus com **91,46%** de confiança. Na foto de **4032 × 3024 px**, a caixa devolvida começou em `(2, 626)` e mediu `2412 × 1561 px`. O teste compara a caixa com a posição do ônibus marcada visualmente na foto. O retângulo monitorado foi escolhido para exercitar a integração e fica dentro da caixa do ônibus. A foto de uma rampa para a demonstração do projeto será adicionada em uma etapa posterior. [Moving Bus on the Road, de Soni Kanago](https://commons.wikimedia.org/wiki/File:Moving_Bus_on_the_Road.jpg) · [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)

## Privacidade e limites

O MobVision é uma prova de conceito educacional para sinalizar possíveis obstruções. Uma caixa pode cobrir parte da rampa na foto mesmo quando o objeto está atrás dela. Perspectiva, iluminação e objetos ocultos podem provocar falsos positivos e falsos negativos. O estado `LIVRE` significa que a análise válida não encontrou uma possível obstrução. Avaliar a acessibilidade física ou uma infração de trânsito exige outras informações.

O fluxo previsto analisa fotos localmente, sem reconhecimento facial, leitura de placas ou identificação individual. A aplicação só deverá gravar uma saída anotada quando solicitada. Use imagens próprias, autorizadas ou adequadamente licenciadas e anonimize dados pessoais antes de publicar exemplos. Uma foto pode conter dados pessoais mesmo quando o software só detecta objetos. As obrigações aplicáveis dependem do contexto, conforme a [Lei Geral de Proteção de Dados Pessoais](https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709.htm).

## Acompanhe o desenvolvimento

- [Regras de negócio](docs/RegrasNegocios.md)
- [Decisões técnicas](docs/DecisoesTecnicas.md)
- [Diário de desenvolvimento](docs/DevDaily.md)
- [Modelo e exportação ONNX](models/README.md)

Fundação Maven → Núcleo de negócio → Integração com YOLO → Terminal e imagens anotadas → Demonstração para o GitHub.

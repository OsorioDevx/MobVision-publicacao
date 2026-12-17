# MobVision

> Tecnologia que enxerga obstáculos. Inclusão que abre caminhos.

Uma rampa ajuda a tornar a cidade mais acessível. Um veículo parado sobre ela pode interromper o caminho. O MobVision nasce para explorar como a visão computacional pode sinalizar esse tipo de situação em uma foto.

**Estado do projeto** · Núcleo de análise implementado e testado com detecções simuladas. A análise de fotos reais começa com a integração do YOLO.

## Como vai funcionar

Você fornece uma foto e delimita, em pixels, o retângulo que representa a rampa. O OpenCV prepara a imagem e o ONNX Runtime executa o modelo YOLO na CPU. O modelo aponta objetos e suas posições. O código Java compara essas posições com a região monitorada e aplica as regras de confiança, categoria e sobreposição. O resultado aparece no terminal. Quando solicitada, uma imagem anotada destaca a rampa e os objetos com rótulos e cores.

```mermaid
flowchart LR
    Foto[Foto] --> OpenCV[OpenCV prepara a imagem]
    OpenCV --> YOLO[ONNX Runtime executa o YOLO]
    YOLO --> Java[Java avalia as detecções]
    Rampa[Região da rampa] --> Java
    Java --> Terminal[Resultado no terminal]
    Java --> Imagem[Imagem anotada sob solicitação]
```

## Como testar o núcleo

Use um **JDK 21** e **Maven 3.9.16**, versão usada para validar esta etapa. Rode os comandos abaixo na raiz do projeto.

```bash
mvn --version
mvn test
mvn verify
```

`mvn --version` mostra qual JDK o Maven está usando. `mvn test` executa os testes de geometria e de análise. Eles fornecem detecções simuladas, como um carro com 92% de confiança cuja caixa cobre 35% da região. Por isso, podem rodar sem fotos, modelo ou bibliotecas nativas. `mvn verify` também empacota o código.

No IntelliJ IDEA, abra o `pom.xml` como projeto Maven, selecione o JDK 21 como SDK do projeto e use esse mesmo JDK no executor do Maven. O Maven integrado ao IntelliJ também pode executar os objetivos `test` e `verify` quando o terminal ainda está sem `mvn` no `PATH`.

## Privacidade e limites

O MobVision é uma prova de conceito educacional para sinalizar possíveis obstruções. Uma caixa pode cobrir parte da rampa na foto mesmo quando o objeto está atrás dela. Perspectiva, iluminação e objetos ocultos podem provocar falsos positivos e falsos negativos. O estado `LIVRE` significa que a análise válida não encontrou uma possível obstrução. Avaliar a acessibilidade física ou uma infração de trânsito exige outras informações.

O fluxo previsto analisa fotos localmente, sem reconhecimento facial, leitura de placas ou identificação individual. A aplicação só deverá gravar uma saída anotada quando solicitada. Use imagens próprias, autorizadas ou adequadamente licenciadas e anonimize dados pessoais antes de publicar exemplos. Uma foto pode conter dados pessoais mesmo quando o software só detecta objetos. As obrigações aplicáveis dependem do contexto, conforme a [Lei Geral de Proteção de Dados Pessoais](https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709.htm).

## Acompanhe o desenvolvimento

- [Regras de negócio](docs/RegrasNegocios.md)
- [Decisões técnicas](docs/DecisoesTecnicas.md)
- [Diário de desenvolvimento](docs/DevDaily.md)

Fundação Maven → Núcleo de negócio → Integração com YOLO → Terminal e imagens anotadas → Demonstração para o GitHub.

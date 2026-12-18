# MobVision

> Tecnologia que enxerga obstáculos. Inclusão que abre caminhos.

Uma rampa ajuda a tornar a cidade mais acessível. Um veículo parado sobre ela pode interromper o caminho. O MobVision nasce para explorar como a visão computacional pode sinalizar esse tipo de situação em uma foto.

**Prova de conceito em Java 21** · Análise local de fotos e vídeos no JavaFX com YOLO11n em CPU. Fotos também podem ser analisadas pelo terminal.

## Uma análise em uma rampa real

Esta rampa fica em Winooski, Vermont. O YOLO11n detectou dois carros ao fundo. As caixas dos carros ficaram fora do retângulo da rampa, e o MobVision retornou `LIVRE` com os limites padrão de 50% de confiança e 20% de cobertura.

| Foto de entrada | Imagem anotada pelo MobVision |
| --- | --- |
| ![Rampa de calçada com piso tátil e dois carros ao fundo](examples/input/rampa-winooski.jpg) | ![A rampa tem um contorno com o rótulo Região monitorada. Os carros detectados estão destacados ao fundo, fora desse contorno.](docs/assets/rampa-winooski-anotada.jpg) |

Foto de **Ezekielf**, disponibilizada sob **CC0 1.0**. A cópia usada no exemplo foi redimensionada para 1360 × 1024 px, teve os metadados da câmera removidos e recebeu máscaras sobre as placas visíveis. A versão da direita foi gerada pelo comando abaixo usando essa cópia. [Foto e autoria no Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Sidewalk_ramp_to_flush_curb_with_flat_tactile_paving_in_Winooski_VT.jpg) · [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/deed.pt-br)

## Como funciona

O OpenCV prepara a foto e o ONNX Runtime executa o YOLO11n na CPU. O adaptador converte as posições detectadas para pixels da imagem original. Em seguida, o código Java compara as caixas com o retângulo monitorado e aplica as regras de confiança, categoria e cobertura. Você configura esse retângulo no terminal. Se pedir a saída anotada, o OpenCV grava uma cópia com contornos e rótulos.

```mermaid
flowchart LR
    Foto[Foto] --> OpenCV[OpenCV prepara a imagem]
    Video[Vídeo local] --> FFmpeg[FFmpeg fornece um quadro por segundo]
    FFmpeg --> OpenCV
    OpenCV --> YOLO[ONNX Runtime executa o YOLO]
    YOLO --> Java[Java avalia as detecções]
    Rampa[Região da rampa] --> Java
    Java --> Terminal[Resultado no terminal ou no JavaFX]
    Java --> Imagem[Foto anotada sob solicitação]
```

## Como reproduzir a demonstração

O projeto foi validado no **Linux Mint x86-64**, com **JDK 21** e **Maven 3.9.16**. Confira o JDK com `java --version` e `mvn --version`. Exporte o modelo para `models/yolo11n.onnx` seguindo o [guia do YOLO11n](models/README.md). Depois, rode os comandos na raiz do projeto.

```bash
mvn package
java -jar target/mobvision-0.1.0-SNAPSHOT.jar \
  --imagem examples/input/rampa-winooski.jpg \
  --regiao 215,192,1000,325 \
  --saida examples/output/rampa-winooski-anotada.jpg
```

```text
Detecções consideradas pelo detector: 2
Resultado: LIVRE
```

`--regiao` recebe `x,y,largura,altura` em pixels da imagem decodificada. A origem é o canto superior esquerdo. Sem `--saida`, o programa apresenta somente o resultado no terminal. Para gerar uma imagem anotada, escolha um novo caminho em PNG ou JPEG. Mantenha a pasta `target/lib` junto ao JAR, pois ela contém as bibliotecas de execução.

`--ajuda` lista as opções. `--modelo` troca o caminho do ONNX, `--confianca` e `--cobertura` ajustam os limites entre 0 e 1 com ponto decimal, e `--categorias` aceita os rótulos COCO em inglês, separados por vírgulas.

O programa retorna código `0` após uma análise válida, `2` para `INDETERMINADO` e `3` quando a análise termina, mas a cópia anotada não pode ser salva.

## Como analisar pelo JavaFX

Em um ambiente gráfico Linux com GTK 3, abra o seletor JavaFX já com a foto da demonstração.

```bash
mvn javafx:run -Djavafx.args=examples/input/rampa-winooski.jpg
```

Use `mvn javafx:run` para escolher outro arquivo pelo botão **Abrir imagem**. Arraste sobre a rampa e, se quiser ajustar o retângulo pelo teclado, edite `X`, `Y`, `Largura` e `Altura` e escolha **Aplicar coordenadas**. A seleção é mantida em pixels da foto quando a janela muda de tamanho.

Depois de selecionar a região, clique em **Analisar região**. A janela usa `models/yolo11n.onnx`, com os limites experimentais de 50% de confiança e 20% de cobertura. O resultado e as caixas aparecem na própria janela. Os contornos tracejados destacam as possíveis obstruções, que também aparecem no resumo com confiança e cobertura.

Para guardar o resultado visual, clique em **Salvar imagem anotada…** depois de uma análise válida e confirme um novo caminho. Use `.png`, `.jpg` ou `.jpeg`. O arquivo mantém as dimensões da foto e inclui a região e os rótulos das detecções. Cancelar o diálogo deixa a imagem apenas na janela.

Na foto de Winooski, preencha `215`, `192`, `1000` e `325` para reproduzir exatamente o retângulo da demonstração. O resultado esperado é `LIVRE`, com duas detecções de carro fora da região. **Copiar --regiao** continua disponível para usar a mesma seleção no terminal.

## Como analisar um vídeo local

Com o modelo em `models/yolo11n.onnx` e `ffmpeg` no `PATH`, use **Abrir vídeo…** no JavaFX. A janela aceita MP4, MOV, MKV, AVI e WebM com codecs disponíveis no FFmpeg. No Linux Mint, o FFmpeg está disponível pelo pacote `ffmpeg` (`sudo apt install ffmpeg`).

1. Marque a rampa no primeiro quadro por arraste ou pelos campos em pixels. Use uma gravação em que a câmera e a rampa mantenham a mesma posição.
2. Clique em **Analisar vídeo**. O programa analisa um quadro por segundo, a partir de 0 s. O botão **Cancelar análise** interrompe o trabalho entre amostras.
3. A janela mostra quantos quadros foram analisados e sinalizados. Ela exibe o primeiro quadro sinalizado ou o primeiro quadro analisado quando nenhum atende aos critérios.
4. Para guardar uma cópia, clique em **Salvar vídeo anotado…** e confirme um novo caminho `.mp4`. Use **Cancelar gravação** para interromper a exportação.

O vídeo é lido localmente, e os quadros usados na análise ficam em memória. O MP4 preserva a cadência dos quadros e inclui a primeira faixa de áudio, quando presente. A região, as caixas e os rótulos ficam visíveis no vídeo. O rótulo **Amostra** indica o segundo de origem das caixas, que são atualizadas a cada amostra. Uma obstrução breve pode ocorrer entre duas amostras, e um objeto em movimento pode sair da própria caixa nesse intervalo.

Para exportar, a instalação precisa ter também `ffprobe` no `PATH` e oferecer o filtro `ass` e os codificadores `libx264` e `aac`. A exportação foi validada com o FFmpeg 6.1.1. [Filtro de anotações do FFmpeg](https://ffmpeg.org/ffmpeg-filters.html#ass)

Para reproduzir a validação, baixe o vídeo de uma rampa de embarque da Muni em São Francisco e abra o clipe. [Vídeo de Evan0512 no Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Exposed_SF_MUNI_bus_wheelchair_ramp_going_in.webm) · [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)

```bash
mkdir -p target/integracao
curl --fail --location --user-agent 'MobVision educational video validation/1.0' \
  --output target/integracao/rampa-onibus.webm \
  https://upload.wikimedia.org/wikipedia/commons/5/5f/Exposed_SF_MUNI_bus_wheelchair_ramp_going_in.webm
mvn javafx:run -Djavafx.args=target/integracao/rampa-onibus.webm
```

Com a região `690,660,435,330`, o clipe de 18,885 s teve 19 quadros analisados e 15 sinalizados. A primeira sinalização foi em 3 s. Nesse clipe, o próprio ônibus opera a rampa, um exemplo de como a caixa de um veículo pode cobrir a região sem comprovar uma obstrução física.

## Como rodar os testes

`mvn test` executa os 47 casos unitários de geometria, análise, terminal, interpretação das detecções e conversão da seleção visual para pixels. Os testes usam dados simulados e rodam sem abrir uma janela, carregar uma foto ou executar o modelo. No IntelliJ IDEA, abra o `pom.xml` como projeto Maven e selecione o JDK 21 como SDK do projeto e do executor Maven.

O perfil opcional de inferência verifica o estado `LIVRE` e a exportação anotada na foto de Winooski. Na foto do ônibus, verifica `POSSIVEL_OBSTRUCAO` e compara a caixa detectada com uma referência visual em pixels. A foto do ônibus fica em `target/integracao` após o download. [Moving Bus on the Road, de Soni Kanago](https://commons.wikimedia.org/wiki/File:Moving_Bus_on_the_Road.jpg) · [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)

```bash
mkdir -p target/integracao
curl --fail --location --user-agent 'MobVision educational image validation/1.0' \
  --output target/integracao/onibus.jpg \
  https://upload.wikimedia.org/wikipedia/commons/3/37/Moving_Bus_on_the_Road.jpg
mvn -Pmodelo-real verify
```

Com o vídeo baixado e o FFmpeg e o FFprobe disponíveis, rode `mvn -Pmodelo-real -Dmobvision.video=target/integracao/rampa-onibus.webm verify` para testar a análise e a exportação do vídeo real.

## Privacidade e limites

O MobVision é uma prova de conceito educacional para sinalizar possíveis obstruções. Uma caixa pode cobrir parte da rampa na foto mesmo quando o objeto está atrás dela. Perspectiva, iluminação e objetos ocultos podem provocar falsos positivos e falsos negativos. O estado `LIVRE` significa que a análise válida não encontrou uma possível obstrução. Avaliar a acessibilidade física ou uma infração de trânsito exige outras informações.

O programa analisa fotos e vídeos localmente, sem reconhecimento facial, leitura de placas ou identificação individual. A aplicação só grava uma saída anotada quando solicitada. Use mídia própria, autorizada ou adequadamente licenciada e anonimize dados pessoais antes de publicar exemplos. Fotos, vídeos e áudio podem conter dados pessoais mesmo quando o software só detecta objetos. As obrigações aplicáveis dependem do contexto. [Lei Geral de Proteção de Dados Pessoais](https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709.htm)

## Acompanhe o desenvolvimento

A comparação só faz sentido depois que as caixas voltam para a escala da foto. A separação entre detector e regras permitiu testar esse cálculo com coordenadas conhecidas, inclusive nos limites exatos, antes de executar o modelo.

- [Regras de negócio](docs/RegrasNegocios.md)
- [Decisões técnicas](docs/DecisoesTecnicas.md)
- [Diário de desenvolvimento](docs/DevDaily.md)
- [Modelo e exportação ONNX](models/README.md)

Os exemplos acima reproduzem a análise de uma foto e de um vídeo local com o mesmo modelo.

Projeto de [OsorioDevx](https://github.com/OsorioDevx). O código-fonte do MobVision é licenciado sob a GNU Affero General Public License v3.0 (AGPL-3.0-only). As fotografias, o modelo YOLO11n e as bibliotecas de terceiros seguem seus próprios termos. [Licença do código](LICENSE) · [Licença do modelo e guia de exportação](models/README.md)

# Regras de negócio

O MobVision investiga se uma foto traz indícios de que um objeto ocupa a região de uma rampa de acessibilidade. O resultado ajuda a sinalizar uma possível obstrução para revisão.

## RN01 — Região monitorada

A pessoa que executa a análise informa um retângulo em pixels da imagem original. A origem da imagem fica no canto superior esquerdo. `x` e `y` indicam esse canto no retângulo, e `largura` e `altura` indicam suas dimensões. As dimensões devem ser positivas e o retângulo inteiro deve caber na imagem. Uma região pode coincidir com a borda da imagem.

O seletor visual devolve o retângulo no mesmo formato do terminal. As margens adicionadas à prévia ficam fora da área selecionável. O redimensionamento da janela muda a prévia e preserva as coordenadas da região na foto.

A análise iniciada pela janela usa a região escolhida e os pixels da foto já aberta. A janela aplica os critérios padrão e apresenta o mesmo estado definido para o terminal.

## RN02 — Detecção de objetos

Cada detecção tem categoria, confiança entre 0 e 1 e uma caixa delimitadora em coordenadas da imagem original. O detector fornece essas informações para o núcleo de negócio.

## RN03 — Confiança mínima

A análise descarta as detecções cuja confiança fica abaixo do limite configurado. O valor experimental é `0,50` (50%). Uma detecção com exatamente 50% passa pelo filtro padrão.

## RN04 — Objetos relevantes

A lista padrão inclui carro, motocicleta, caminhão, ônibus e bicicleta. A configuração pode incluir outras categorias disponíveis no modelo. Os rótulos dessas cinco categorias no COCO são `car`, `motorcycle`, `truck`, `bus` e `bicycle`. Pessoas e cadeiras de rodas ficam fora da lista padrão de possíveis obstáculos. O COCO oferece a classe `person` e não tem classe própria para cadeira de rodas. [Lista de categorias COCO](https://docs.ultralytics.com/datasets/detect/coco/#dataset-yaml)

## RN05 — Cobertura da região monitorada

Divida a área da interseção entre a caixa do objeto e a região monitorada pela área da região monitorada. Se a região tem `1.000 px²` e a interseção tem `350 px²`, a cobertura é de 35%. Caixas sem interseção ou que só encostam na borda têm cobertura zero.

O IoU divide a interseção pela área da união dos dois retângulos. Para a regra da rampa, interessa a fração da região monitorada coberta na foto. A caixa pode incluir espaço vazio, e a perspectiva pode fazer um veículo atrás da rampa parecer estar sobre ela.

## RN06 — Possível obstrução

Uma detecção pode indicar uma possível obstrução quando a categoria é relevante, a confiança atinge o limite e a cobertura é maior ou igual ao limite configurado. O valor inicial de cobertura é `0,20` (20%). Os dois limites são experimentais e carecem de validação científica ou legal. Ambos aceitam valores entre 0 e 1. Com cobertura mínima zero, qualquer interseção de área positiva pode contar. Caixas separadas ou que só se tocam continuam fora do resultado.

## RN07 — Resultado

| Estado | Quando usar |
| --- | --- |
| `LIVRE` | A análise é válida e nenhuma detecção atende a todos os critérios. |
| `POSSIVEL_OBSTRUCAO` | Ao menos uma detecção atende a todos os critérios. |
| `INDETERMINADO` | A análise não pôde produzir um resultado válido. |

Uma análise válida pode retornar zero detecções. `LIVRE` descreve o que a análise encontrou na foto. A acessibilidade real depende das condições do local.

## RN08 — Falhas de processamento

Imagem inválida, região fora dos limites, modelo indisponível e falha de inferência resultam em `INDETERMINADO`, com uma mensagem que indique a causa. Assim, uma falha fica distinta de uma análise válida que retorna zero detecções.

O núcleo valida as dimensões recebidas e os limites da região antes da detecção. Dimensões não positivas do retângulo são rejeitadas ao construí-lo. A infraestrutura sinaliza erros ao abrir uma imagem ou um modelo e rejeita tensores incompatíveis. Uma falha na análise é exibida como `INDETERMINADO`. Pelo terminal, esse estado tem código de saída `2`.

O programa só grava uma imagem anotada após uma análise válida e mediante solicitação. No terminal, a solicitação usa `--saida`. Na janela, exige clicar em **Salvar imagem anotada…** e confirmar o destino. A cópia usa um caminho novo, mantém as dimensões da imagem decodificada e identifica a região e os objetos com rótulos. Uma falha na gravação preserva o resultado da análise. Pelo terminal, a falha tem código de saída `3`.

## RN09 — Análise por amostragem de vídeo

Para um vídeo local, a região escolhida no quadro inicial é aplicada aos demais quadros amostrados. A análise usa um quadro por segundo e mantém os critérios padrão das fotos. A posição da rampa deve permanecer estável no enquadramento durante o trecho analisado.

O vídeo é sinalizado como `POSSIVEL_OBSTRUCAO` quando pelo menos uma amostra atende aos critérios. `LIVRE` exige uma leitura completa das amostras sem candidatos. Falha de decodificação, mudança nas dimensões dos quadros ou falha de inferência encerram a análise com `INDETERMINADO`. Um cancelamento é apresentado como tal. Eventos entre amostras podem passar despercebidos.

Após uma análise válida, **Salvar vídeo anotado…** permite escolher e confirmar um novo destino em MP4. A cópia mostra a região monitorada e as detecções da amostra com rótulos. As caixas podem ficar defasadas até a próxima amostra se um objeto se mover. A origem e arquivos existentes são preservados. Alterar a região ou abrir outra mídia exige uma nova análise. Uma falha ou o cancelamento da gravação preservam o resultado da análise na janela.

## Exemplos para a implementação

| Cenário com os limites padrão | Resultado esperado |
| --- | --- |
| Carro com 92% de confiança e 35% de cobertura | `POSSIVEL_OBSTRUCAO` |
| Carro com 50% de confiança e 20% de cobertura | `POSSIVEL_OBSTRUCAO` |
| Carro com 49% de confiança e 35% de cobertura | `LIVRE` |
| Carro com 92% de confiança e 19% de cobertura | `LIVRE` |
| Pessoa dentro da região, sem outras detecções relevantes | `LIVRE` |
| Região excede a borda da imagem ou a inferência falha | `INDETERMINADO` |

## Histórico

- 17/12/2026 · A fundação registra as regras RN01 a RN08 e os limites experimentais. A implementação e a validação em testes estão previstas para as próximas etapas.
- 17/12/2026 · O núcleo implementa a cobertura e os filtros. Os testes simulam falhas de detecção e verificam o comportamento ao configurar cobertura mínima zero.
- 17/12/2026 · O adaptador YOLO11n começa a fornecer detecções em pixels da imagem original. A regra de cobertura usa as caixas remapeadas e recortadas nos limites da foto.
- 17/12/2026 · O terminal passa a aceitar a região em pixels, a mostrar os estados da análise e a gravar anotações sob solicitação.
- 18/12/2026 · A análise de vídeo local foi adicionada com amostragem de um quadro por segundo e região fixa.
- 18/12/2026 · O JavaFX passou a exportar o vídeo anotado sob solicitação, com caixas atualizadas na cadência das amostras.

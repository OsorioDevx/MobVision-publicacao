# Modelo YOLO11n

O MobVision usa o YOLO11n de detecção da Ultralytics, treinado nas 80 classes do COCO. Os pesos `yolo11n.pt` vêm da versão de ativos `v8.3.0`. A instalação Python serve para exportar o arquivo ONNX. A análise roda em Java com o ONNX Runtime CPU. O modelo é oferecido sob AGPL-3.0 ou licença Enterprise. [Pesos oficiais](https://github.com/ultralytics/assets/releases/tag/v8.3.0) · [Licenciamento Ultralytics](https://www.ultralytics.com/license)

## Exportação local

Na raiz do repositório, use Python 3.12 com `venv` e `curl`. As versões abaixo foram usadas na exportação validada no Linux Mint x86-64.

```bash
export_dir=$(mktemp -d)
python3 -m venv "$export_dir/venv"
"$export_dir/venv/bin/python" -m pip install \
  --index-url https://download.pytorch.org/whl/cpu \
  'torch==2.7.1' 'torchvision==0.22.1'
"$export_dir/venv/bin/python" -m pip install 'ultralytics==8.3.228' 'onnx==1.19.1'

mkdir -p models "$export_dir/config/Ultralytics"
curl --fail --location --output models/yolo11n.pt \
  https://github.com/ultralytics/assets/releases/download/v8.3.0/yolo11n.pt
printf '%s  %s\n' '0ebbc80d4a7680d14987a577cd21342b65ecfd94632bd9a8da63ae6417644ee1' \
  models/yolo11n.pt | sha256sum --check

YOLO_CONFIG_DIR="$export_dir/config" YOLO_AUTOINSTALL=false "$export_dir/venv/bin/yolo" export \
  model=models/yolo11n.pt format=onnx imgsz=640 batch=1 dynamic=False \
  half=False simplify=False opset=17 nms=False device=cpu
```

O resultado é `models/yolo11n.onnx`. O Git ignora os arquivos `.pt` e `.onnx` nessa pasta. O SHA-256 do ONNX usado na validação foi `448ddf276ad9ac6fc6f0961140b0e0016d5e6746bfc609371b20d9c65c72d00f`. O hash identifica esse arquivo e pode mudar com os metadados de uma nova exportação. [Exportador da Ultralytics 8.3.228](https://github.com/ultralytics/ultralytics/blob/v8.3.228/ultralytics/engine/exporter.py)

## Contrato conferido com o ONNX Runtime

| Tensor | Tipo e forma | Conteúdo |
| --- | --- | --- |
| `images` | FP32 `[1, 3, 640, 640]` | Uma imagem RGB com três canais em planos separados e valores normalizados de 0 a 1. |
| `output0` | FP32 `[1, 84, 8400]` | Para cada uma das 8.400 caixas candidatas, quatro valores (`centroX`, `centroY`, `largura`, `altura`) e 80 escores de classe. |

O adaptador usa diretamente o maior escore de classe de cada candidata. Aplica supressão de caixas duplicadas por classe em Java, remove as margens adicionadas na preparação da imagem e devolve as caixas em pixels da imagem original. O adaptador valida as formas, o tipo FP32 e a ordem das categorias no metadado `names`.

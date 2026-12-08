# CG TP2 — Rasterizador 2D com Antialiasing

Trabalho prático 2 de Computação Gráfica (PUC Minas). É uma aplicação desktop em **Java 21 + JavaFX** que monta uma cena com retas, circunferências e polígonos e a rasteriza de três formas, para comparação:

1. sem antialiasing;
2. com superamostragem (SSAA);
3. com amostragem por área exata.

Todos os algoritmos de rasterização e de antialiasing foram implementados no projeto e trabalham sobre uma matriz de pixels própria. O JavaFX é usado apenas na interface, para exibir a matriz. A biblioteca `ImageIO` é usada apenas para codificar o arquivo PNG.

O projeto parte do [TP1](../tp1/README.md), que está na pasta `tp1`. Os itens reaproveitados são listados em [Reaproveitamento do TP1](#reaproveitamento-do-tp1).

- Documento técnico e análise comparativa: [docs/relatorio-tecnico.md](docs/relatorio-tecnico.md)
- Roteiro da apresentação de 5 minutos: [docs/roteiro-apresentacao.md](docs/roteiro-apresentacao.md)
- Imagens geradas pela aplicação: [docs/imagens/](docs/imagens/)

---

## Requisitos do enunciado e onde estão no código

Os caminhos são relativos a `src/main/java/cg/tp2/`.

| Requisito | Implementação |
|---|---|
| a) Rasterização de 3 primitivas | Retas: `algorithms/rasterization/DDALine.java` e `BresenhamLine.java`. Circunferência: `BresenhamCircle.java`. Polígonos: arestas e preenchimento por varredura. Traçados espessos: `algorithms/geometry/RegionBuilder.java` |
| b) Preenchimento de polígonos | `algorithms/rasterization/ScanlineFill.java`: varredura com Tabela de Arestas (ET) e Tabela de Arestas Ativas (AET), regra par-ímpar |
| c) Superamostragem | `algorithms/antialiasing/Supersampling.java`: grade k × k por pixel, seguida de redução filtrada |
| d) Segunda técnica | `algorithms/antialiasing/AreaSampling.java`: amostragem por área exata. Também há média ponderada (filtros tenda e gaussiano) em `DownsampleFilter.java` |
| e) Mesma cena com e sem AA | Opção "Técnica" no painel Renderização (teclas 1, 2 e 3) e janela **Comparar técnicas** |
| f) Resolução e parâmetros configuráveis | Painel Renderização: largura, altura, fator k, filtro, espessura do traço e algoritmo de reta |
| g) Exportação em PNG | Botão **Exportar PNG**, janela de comparação e `BatchExport` (`io/PngWriter.java`) |
| Fundo branco, traçado preto | `render/SceneRenderer.java` (fundo) e `model/Style.java` (padrão) |
| Conversão de coordenadas | `raster/Viewport.java`: transformação janela → viewport, do mundo para o dispositivo |

---

## Como executar

É necessário o **JDK 21**. O Maven não precisa estar instalado, porque o projeto inclui o Maven Wrapper. Execute os comandos dentro da pasta `tp2`:

```bash
cd tp2
./mvnw javafx:run        # Linux / macOS
mvnw.cmd javafx:run      # Windows
```

Para executar os testes automatizados (51 testes):

```bash
./mvnw test
```

Para regenerar as imagens e a tabela de tempos do relatório (`docs/imagens/`) sem abrir a interface:

```bash
./mvnw compile
java -Djava.awt.headless=true -cp target/classes cg.tp2.BatchExport docs/imagens
```

---

## Manual de utilização

A janela é dividida em quatro áreas:

- **barra de ferramentas**, no topo;
- **imagem gerada**, no centro, ampliada para que os pixels fiquem visíveis;
- **painéis**, à direita;
- **barra de status**, na base. Ela mostra a instrução da ferramenta ativa e a posição do mouse, em coordenadas do mundo e em pixel (coluna, linha).

Ao abrir, a aplicação carrega uma **cena de exemplo** preparada para evidenciar o aliasing.

### Barra de ferramentas

| Controle | Função |
|---|---|
| **Selecionar** | Clique sobre uma figura para selecioná-la (destaque em laranja). O botão direito limpa a seleção. |
| **Reta** | Clique no ponto inicial e depois no final. O botão direito cancela. |
| **Polígono** | Um clique por vértice. Feche com o botão direito ou clicando sobre o 1º vértice. |
| **Circunferência** | Clique no centro e depois em um ponto da borda, que define o raio. |
| **Desfazer** | Remove a última figura. Atalho: Ctrl+Z. |
| **Limpar** | Remove todas as figuras. |
| **Cena de exemplo** | Recarrega a cena de demonstração. |
| **Zoom** | Ampliação da exibição (1× a 16×). Não altera a imagem gerada. |
| **Grade de pixels** | Desenha o contorno dos pixels quando o zoom é 6× ou mais. |
| **Exportar PNG...** | Salva a imagem atual na resolução configurada. |
| **Comparar técnicas...** | Abre as três técnicas lado a lado. Veja abaixo. |

Durante o desenho, a pré-visualização aparece em azul. Ela e o destaque da seleção não fazem parte da imagem exportada.

### Painel Renderização

Qualquer alteração neste painel renderiza a cena de novo.

- **Resolução da imagem:** largura e altura em pixels, de 16×12 até 4000×4000, ou uma das predefinições. A cena é sempre a mesma: só muda a quantidade de pixels usada para representá-la. Ao trocar a resolução, o zoom é ajustado automaticamente.
- **Técnica:**
  - *Sem antialiasing*: cada pixel é 100% pintado ou não é pintado.
  - *Superamostragem (SSAA)*: a cena é rasterizada k vezes maior e reduzida pela média das k² amostras de cada pixel.
  - *Amostragem por área*: cada pixel recebe a cor na proporção exata da sua área coberta pela figura.
  - Atalhos: teclas **1**, **2** e **3**.
- **Fator k:** amostras por eixo da superamostragem, de 2 a 16, ou seja, k² amostras por pixel. Só é usado na SSAA.
- **Filtro de redução:** só é usado na SSAA.
  - *Caixa*: média simples das amostras do pixel.
  - *Tenda* e *Gaussiano*: médias ponderadas, que também usam amostras dos pixels vizinhos.
- **Espessura:** espessura do traçado em pixels da imagem final.
- **Algoritmo de reta:** DDA ou Bresenham. Só é usado sem antialiasing, para traçados de espessura ≤ 1.
- **Última renderização:** técnica, resolução, tempo gasto e número de amostras avaliadas.

Na superamostragem, o produto largura × altura × k² é limitado a 64 milhões de amostras, para não esgotar a memória. Se o limite for ultrapassado, a aplicação avisa e mantém os parâmetros anteriores.

### Painel Desenho (próximas figuras)

- **Contorno** e sua cor. O padrão é preto.
- **Preencher**: preenche polígonos e circunferências com a cor escolhida. O padrão é cinza.

### Painel Figuras da cena

Lista as figuras na ordem de desenho: as últimas ficam por cima. Selecionar um item destaca a figura. Os botões são:

- **Remover**: remove a figura. Atalho: Delete.
- **Preencher / esvaziar**: liga ou desliga o preenchimento.
- **Aplicar estilo**: aplica à figura as opções do painel Desenho.

**Exportar ampliada**: quando marcada, o PNG é salvo com o zoom da tela, o que é útil para mostrar os pixels em um relatório.

### Janela Comparar técnicas

Gera a cena atual, com a resolução e os parâmetros do painel, nas três técnicas lado a lado. Cada imagem mostra o tempo e o número de amostras. As barras de rolagem são sincronizadas: arrastar uma imagem move as outras, o que permite comparar a mesma região ampliada.

O botão **Exportar as 3 imagens** salva os três PNGs numa pasta.

---

## Arquitetura

```
src/main/java/cg/tp2/
├── App.java                     ponto de entrada JavaFX
├── BatchExport.java             gera as imagens e os tempos do relatório (sem interface)
├── model/                       cena em coordenadas do mundo (double), sem JavaFX
│   ├── Point, Style, LineAlgorithm
│   ├── Shape (sealed) → Line, Polygon, Circle
│   └── Scene, SampleScene
├── raster/                      RasterImage (matriz de pixels), Viewport (mundo → dispositivo), Pixel
├── algorithms/
│   ├── rasterization/           DDALine, BresenhamLine, BresenhamCircle (TP1), ScanlineFill (ET/AET)
│   ├── geometry/                Contour, Region, RegionBuilder (traçados e preenchimentos como regiões)
│   └── antialiasing/            Supersampling + DownsampleFilter, AreaSampling + AxisClipper
├── render/                      SceneRenderer (as três técnicas), AliasedRasterizer, RenderSettings
├── io/                          PngWriter
└── ui/                          interface JavaFX (janela, painéis, ferramentas, comparação)
```

Fluxo de uma renderização:

```
Scene (mundo) ──Viewport──► coordenadas do dispositivo ──RegionBuilder──► regiões poligonais
     │
     ├─ Sem AA ........ ScanlineFill / DDA / Bresenham na resolução W × H
     ├─ SSAA .......... ScanlineFill na resolução kW × kH ──Supersampling──► W × H
     └─ Área .......... AreaSampling: cobertura exata de cada pixel ──► mistura com o fundo
```

Os pacotes `model`, `raster`, `algorithms` e `render` não dependem do JavaFX. Por isso cada algoritmo é testado isoladamente em `src/test/` e as imagens do relatório são geradas sem interface gráfica.

---

## Decisões de implementação

1. **A cena é contínua e independente da resolução.** As figuras ficam em coordenadas do mundo (x ∈ [−200, 200], y ∈ [−150, 150], Y para cima). A `Viewport` converte para pixels em qualquer resolução, sem distorcer: se a proporção não for 4:3, a cena é centralizada.
2. **O pixel é um quadrado.** O pixel (i, j) ocupa [i, i+1] × [j, j+1] e tem centro em (i + 0,5; j + 0,5). A amostragem pontual testa o centro; a amostragem por área mede a fração do quadrado que está coberta.
3. **Traçados são regiões.** Um traçado de espessura w é a faixa de largura w ao redor da figura:
   - para a reta, um retângulo prolongado w/2 em cada ponta;
   - para o polígono, um anel com junções em quina (miter);
   - para a circunferência, uma coroa circular.

   Assim as três técnicas rasterizam exatamente a mesma forma ideal e a comparação é justa.
4. **Sem antialiasing, traçados de espessura ≤ 1** usam os algoritmos clássicos de 1 pixel (DDA ou Bresenham para retas, Bresenham para circunferências). Traçados mais grossos usam a região preenchida por varredura.
5. **Na superamostragem a espessura é multiplicada por k**, porque a espessura é dada em pixels da imagem final. Sem isso, uma reta de 1 pixel viraria 1 subpixel e ficaria quase transparente depois da redução.
6. **Circunferências viram polígonos regulares** com o número de lados escolhido para que o erro seja menor que 0,01 pixel. Isso permite usar a mesma varredura e o mesmo cálculo de área dos polígonos.
7. **Composição na amostragem por área:** cada região é misturada ao fundo com opacidade igual à cobertura (operação "over"). Duas figuras que se tocam exatamente podem deixar uma emenda clara. Essa limitação é conhecida e está discutida no relatório.
8. **Ordem de desenho:** em cada figura, o preenchimento vem antes do contorno. Entre as figuras vale a ordem da lista (algoritmo do pintor).
9. **Polígonos auto-intersectantes** são preenchidos pela regra par-ímpar na varredura. Na amostragem por área vale a soma das áreas com sinal. Para polígonos simples, os dois critérios coincidem.

---

## Reaproveitamento do TP1

| Item do TP1 | Uso no TP2 |
|---|---|
| `DDALine`, `BresenhamLine`, `BresenhamCircle`, `LineRasterizer` e os seus testes | Copiados sem alteração de lógica. São usados nos traçados de 1 pixel sem antialiasing e na pré-visualização. |
| `Point`, `LineAlgorithm`, a interface selada `Shape` | Adaptados: coordenadas no mundo, estilo de contorno e preenchimento, figuras imutáveis. |
| Ferramentas (`Tool`, `LineTool`, `PolygonTool`, `CircleTool`) | Adaptadas para coordenadas contínuas do mundo. |
| Teste de ponto em polígono (par-ímpar) | Usado na seleção por clique. |
| Ideia de recorte (Cohen-Sutherland / Liang-Barsky) | Na amostragem por área, o recorte de polígonos (Sutherland–Hodgman) contra o quadrado do pixel. |
| `Controls`, `ColorUtil`, estilo da interface, empacotamento para Windows | Reaproveitados com pequenas extensões. |

Não foram trazidos o recorte de retas, as transformações geométricas e o preenchimento por semente (Boundary/Flood Fill). O preenchimento por semente não funciona bem com bordas suavizadas, pois os tons intermediários fazem o preenchimento "vazar" ou deixar falhas. Por isso foi substituído pela varredura.

---

## Executável e instalador para Windows

O instalador é gerado pelo `jpackage` (JDK 21) a partir de uma imagem de runtime criada pelo `jlink`. A instalação já inclui o Java e o JavaFX.

O `jpackage` só gera pacotes de Windows num computador Windows. Há duas formas de gerá-los:

- **GitHub Actions** (a partir de qualquer sistema): no repositório, abrir *Actions → Windows installer (TP2) → Run workflow*. Ao final, os arquivos ficam em *Artifacts*.
- **Em um computador Windows**, com JDK 21 e [WiX Toolset 3](https://github.com/wixtoolset/wix3/releases) instalados, dentro da pasta `tp2`:

  ```powershell
  powershell -ExecutionPolicy Bypass -File packaging\windows\build-installer.ps1
  ```

Arquivos gerados em `tp2\dist\`: `CG-TP2-1.0.0.exe` (instalador) e `CG-TP2-1.0.0-portable.zip` (executável portátil).

---

## Uso de inteligência artificial

Conforme exigido pelo enunciado: o código-fonte, os testes e a documentação deste trabalho foram produzidos com auxílio de IA generativa (Claude, da Anthropic, por meio do Claude Code). Os detalhes estão na seção "Declaração de uso de IA" do [documento técnico](docs/relatorio-tecnico.md#declaração-de-uso-de-ia).

# Rasterizador 2D com Antialiasing — Documento Técnico

**Disciplina:** Computação Gráfica — PUC Minas
**Trabalho Prático 2**
**Integrantes:** _(preencher)_

---

## 1. Introdução

Uma imagem digital é uma amostragem discreta de uma cena contínua. Rasterizar uma primitiva consiste em decidir, para cada pixel, quanto da cor da primitiva ele deve receber.

Na abordagem mais simples, a **amostragem pontual**, o pixel é 100% pintado se o seu centro está dentro da primitiva e 0% caso contrário. Essa decisão binária produz o **aliasing**, que aparece de três formas:

- bordas em degraus;
- detalhes menores que um pixel que somem ou aparecem de forma irregular;
- padrões de moiré em regiões com muitas bordas próximas.

Este trabalho implementa um rasterizador 2D para retas, circunferências e polígonos (com e sem preenchimento) e duas técnicas de antialiasing:

1. **superamostragem** (supersampling), com filtros de redução por média simples e por média ponderada;
2. **amostragem por área**, com cálculo exato da área de cada pixel coberta pela primitiva.

Em seguida, as técnicas são comparadas quanto à qualidade visual, ao custo computacional e ao impacto da resolução.

## 2. Representação da cena e conversão de coordenadas

A cena é descrita em **coordenadas do mundo**, contínuas (`double`), numa janela de 400 × 300 unidades com origem no centro e eixo Y para cima. Ela independe da resolução: a mesma cena pode ser gerada em 100×75 ou em 1600×1200 pixels.

A classe `Viewport` faz a transformação **janela → viewport** para uma imagem de W × H pixels, com escala uniforme s = min(W/400, H/300):

```
xd = dx + (xw + 200) · s
yd = dy + (150 − yw) · s        (o eixo Y é invertido: a linha 0 da imagem é a de cima)
```

Os deslocamentos dx e dy centralizam a cena quando a proporção da imagem não é 4:3.

As coordenadas do dispositivo também são contínuas. O pixel (i, j) é o quadrado [i, i+1] × [j, j+1], com centro em (i + 0,5; j + 0,5). Esse modelo de pixel como área é a base das duas técnicas de antialiasing.

## 3. Algoritmos de rasterização (sem antialiasing)

### 3.1 Retas — DDA e Bresenham

Os dois algoritmos vêm do TP1 e são usados para traçados de 1 pixel:

- **DDA**: avança 1 pixel por passo no eixo de maior variação e soma um incremento fracionário ao outro eixo, com arredondamento a cada passo.
- **Bresenham**: usa apenas aritmética inteira. Um parâmetro de decisão p indica de que lado da reta ideal está o ponto médio entre os dois pixels candidatos.

### 3.2 Circunferência — Bresenham (ponto médio)

Também vem do TP1. Calcula um octante a partir do topo, com d₀ = 3 − 2r, e obtém os outros sete por simetria.

### 3.3 Preenchimento de polígonos — varredura com ET/AET

A classe `ScanlineFill` preenche qualquer região poligonal, inclusive com buracos, pela regra par-ímpar. Os passos são:

1. **Tabela de Arestas (ET).** Para cada aresta não horizontal, guarda-se a primeira e a última linha de varredura que ela cruza, o x de interseção na primeira linha e o inverso da inclinação (dx/dy). A linha j é amostrada no centro, em y = j + 0,5. Uma aresta cobre as linhas com y_min ≤ j + 0,5 < y_max; esse intervalo semiaberto evita contar duas vezes os vértices compartilhados.
2. **Tabela de Arestas Ativas (AET).** A cada linha:
   - entram as arestas que começam nela;
   - saem as que terminaram;
   - a lista é ordenada por x.
3. **Preenchimento.** Pintam-se os pixels cujo centro está entre a 1ª e a 2ª interseção, entre a 3ª e a 4ª, e assim por diante.
4. **Atualização incremental.** Para a linha seguinte, x ← x + dx/dy, sem recalcular a interseção.

Polígonos adjacentes que compartilham uma aresta não se sobrepõem nem deixam falhas. Isso é verificado por teste automatizado.

### 3.4 Traçados como regiões

Para que as três técnicas rasterizem exatamente a mesma forma, todo traçado de espessura w é convertido numa **região poligonal** (`RegionBuilder`):

| Primitiva | Região do traçado |
|---|---|
| Reta AB | Retângulo de largura w ao redor de AB, prolongado w/2 em cada ponta |
| Polígono | Anel entre o polígono deslocado w/2 para fora e w/2 para dentro, com junções em quina (*miter*). Cada vértice é deslocado ao longo da bissetriz m = (n₁ + n₂)/‖n₁ + n₂‖ por h/(m·n₁), onde n₁ e n₂ são as normais externas das arestas vizinhas |
| Circunferência | Coroa entre os raios r − w/2 e r + w/2 |

O preenchimento de um polígono é o próprio polígono. O preenchimento de uma circunferência é o disco.

As circunferências são aproximadas por polígonos regulares de N lados. N é escolhido para que a flecha r·(1 − cos(π/N)), que é a maior distância entre o arco e a corda, fique abaixo de 0,01 pixel. Assim a aproximação é imperceptível.

Os contornos têm orientação normalizada: os externos têm área positiva e os buracos, área negativa. Isso serve às duas técnicas:

- a varredura aplica a regra par-ímpar;
- a amostragem por área soma as áreas com sinal.

**Modo sem antialiasing:**

- traçados de espessura ≤ 1 usam DDA ou Bresenham;
- traçados mais grossos e todos os preenchimentos usam a varredura da seção 3.3.

## 4. Antialiasing 1 — Superamostragem (SSAA)

A superamostragem aumenta a taxa de amostragem:

1. A cena é rasterizada com o mesmo algoritmo da seção 3 (amostragem pontual), numa imagem de **kW × kH** pixels. Para isso basta usar uma `Viewport` k vezes maior. A espessura do traçado também é multiplicada por k, porque ela é definida em pixels da imagem final.
2. Cada pixel final passa a corresponder a uma grade regular de **k × k amostras**.
3. A imagem grande é **reduzida** para W × H. A cor de cada pixel é uma média das amostras, definida por um filtro de reconstrução.

Se uma borda cobre, por exemplo, 6 das 16 amostras de um pixel (k = 4), o pixel recebe 6/16 da cor. Com k² amostras há k² + 1 níveis possíveis de intensidade.

**Filtros implementados** (`DownsampleFilter`). O filtro é separável: uma passada horizontal e depois uma vertical. Os pesos dependem da distância d entre a amostra e o centro do pixel e são normalizados para somar 1.

| Filtro | Peso | Suporte |
|---|---|---|
| Caixa (média simples) | 1, se \|d\| < 0,5 | apenas o próprio pixel |
| Tenda (média ponderada) | 1 − \|d\| | raio de 1 pixel |
| Gaussiano (média ponderada) | e^(−d²/2σ²), σ = 0,5 | raio de 1,5 pixel |

Nos filtros ponderados, as amostras próximas do centro pesam mais e as dos pixels vizinhos também contribuem.

**Custo:**

- O tempo cresce com W·H·k², pela rasterização e pela redução.
- A memória também cresce com W·H·k². Em 800×600 com k = 8 são 30,7 milhões de amostras, cerca de 123 MB só para a imagem grande. A aplicação limita a 64 milhões de amostras.

## 5. Antialiasing 2 — Amostragem por área exata

Na amostragem por área (não ponderada), a intensidade do pixel é a **fração da sua área coberta** pela primitiva:

```
intensidade(i, j) = área( região ∩ [i, i+1] × [j, j+1] )
```

A cor final é a mistura cor·α + fundo·(1 − α), com α igual a essa cobertura.

A implementação (`AreaSampling`) calcula essa área **exatamente**, por recorte de polígonos:

1. **Recorte em faixas.** Para cada linha j, cada contorno da região é recortado pelo algoritmo de **Sutherland–Hodgman** (`AxisClipper`) contra a faixa j ≤ y ≤ j + 1. Sobram apenas as poucas arestas que passam por essa linha.
2. **Recorte por pixel.** Para cada pixel i da faixa, o pedaço é recortado contra i ≤ x ≤ i + 1. O resultado é o polígono região ∩ pixel.
3. **Área.** A área desse polígono é obtida pela **fórmula do laço** (*shoelace*): A = ½ Σ (xₖ·yₖ₊₁ − xₖ₊₁·yₖ). Os buracos têm área negativa e são descontados automaticamente.

O Sutherland–Hodgman percorre as arestas P→Q aplicando os quatro casos (dentro→dentro, dentro→fora, fora→dentro, fora→fora). É a extensão para polígonos do recorte de retas estudado no TP1.

Como o pixel é convexo, o recorte funciona também para polígonos côncavos.

O resultado equivale a uma superamostragem com **infinitas amostras e filtro caixa**. Dois testes automatizados confirmam isso:

- a soma das coberturas de todos os pixels é igual à área analítica da região, com erro < 10⁻⁹;
- a SSAA converge para a amostragem por área quando k cresce.

**Custo.** A técnica não depende de k, mas de quantos pixels a primitiva toca e de quantos vértices o pedaço tem em cada faixa. Os pixels internos também são avaliados, mas com recortes de polígonos muito pequenos.

## 6. Metodologia dos experimentos

- **Cena:** a cena de exemplo da aplicação (`SampleScene`). Ela contém:
  - retas quase horizontal e quase vertical;
  - um leque de 16 retas;
  - 4 circunferências concêntricas;
  - uma estrela côncava preenchida;
  - um disco preenchido;
  - um polígono côncavo só com contorno;
  - 4 discos pequenos, com raios de 1 a 3,5 pixels em 200×150;
  - uma cunha fina preenchida.
- **Parâmetros:** espessura de 1 pixel, fundo branco, traçado preto e preenchimento cinza.
- **Resoluções:** 100×75, 200×150, 400×300 e 800×600.
- **Tempo:** 3 execuções de aquecimento da JVM e depois a **mediana de 7 execuções**, rodando em uma única thread. Ambiente: Intel Core i5-13420H, OpenJDK 21.
- **Erro:** diferença absoluta média e máxima, em níveis de cinza (0–255), em relação à amostragem por área, que é a cobertura exata. Só entram os pixels que não são fundo em pelo menos uma das imagens.
- **Reprodução:** tudo é gerado por `cg.tp2.BatchExport`. Ver o README.

## 7. Resultados

### 7.1 Comparação visual

**Cena inteira em 200×150** (ampliada 3×):

![Comparação 200×150](imagens/comparacao-200x150.png)

**Detalhes ampliados em 200×150:**

![Leque](imagens/detalhe-leque.png)
![Estrela](imagens/detalhe-estrela.png)
![Discos pequenos](imagens/detalhe-discos.png)

**Efeito do fator k** (filtro caixa):

![Fatores](imagens/detalhe-fatores.png)

**Efeito do filtro de redução** (k = 4):

![Filtros](imagens/detalhe-filtros.png)

**Resolução baixa (100×75) e alta (800×600):**

![Comparação 100×75](imagens/comparacao-100x75.png)
![Comparação 800×600](imagens/comparacao-800x600.png)

### 7.2 Tempo e erro

Tempos medianos em milissegundos. O erro médio está em níveis de cinza, em relação à amostragem por área. Tabela completa em [`imagens/tempos.csv`](imagens/tempos.csv).

| Técnica | 200×150: tempo | 200×150: erro | 800×600: tempo | 800×600: erro | Amostras/pixel |
|---|---:|---:|---:|---:|---:|
| Sem antialiasing | 0,14 | 45,5 | 0,50 | 24,7 | 1 |
| SSAA 2×2, caixa | 2,0 | 10,3 | 27,3 | 4,3 | 4 |
| SSAA 4×4, caixa | 5,5 | 4,4 | 80,3 | 1,8 | 16 |
| SSAA 8×8, caixa | 17,8 | 1,7 | 271,7 | 0,7 | 64 |
| SSAA 4×4, tenda | 10,8 | 12,3 | 163,3 | 4,7 | 16 |
| SSAA 4×4, gaussiano | 14,6 | 15,8 | 231,8 | 6,8 | 16 |
| Amostragem por área | 3,0 | 0 (referência) | 20,0 | 0 (referência) | exata |

## 8. Discussão

### 8.1 Qualidade visual

**Sem antialiasing**, todos os sintomas clássicos de aliasing aparecem:

- degraus longos nas retas quase horizontais e quase verticais;
- retas do leque com "espessura" aparente variando conforme a inclinação. A reta a 45° parece mais fina, porque os seus pixels se tocam só pelos cantos;
- circunferências com contorno irregular;
- discos pequenos que viram cruzes ou quadrados (o menor deles é um único pixel);
- em 100×75, a cunha fina se fragmenta em pedaços desconexos. É o caso mais grave: detalhes menores que um pixel são amostrados "por sorte", conforme o centro do pixel caia dentro ou fora deles.

**Superamostragem com filtro caixa:**

- As bordas ganham tons intermediários e os degraus se tornam suaves, já com k = 4.
- Com k = 2 só há 5 níveis de cinza, e alguns degraus ainda são perceptíveis nas retas quase horizontais.
- O erro médio cai aproximadamente pela metade a cada duplicação de k: 10,3 → 4,4 → 1,7 em 200×150. Entre k = 8 e k = 16 a diferença visual é desprezível.
- Os discos pequenos passam a ter a intensidade proporcional ao seu tamanho, em vez de aparecer ou sumir.

**Filtros ponderados (tenda e gaussiano):**

- Produzem bordas ainda mais suaves e reduzem o moiré no centro do leque.
- Em troca, **borram** a imagem: as retas horizontais e verticais, que eram exatamente pretas, ficam cinza-escuro e ganham halos nos pixels vizinhos.
- Por isso o erro em relação à cobertura exata aumenta (12,3 e 15,8, contra 4,4 da caixa).
- Isso não significa qualidade pior em todos os sentidos. Esses filtros atenuam melhor as frequências altas, que causam o aliasing, mas sacrificam a nitidez. É o compromisso clássico entre serrilhado e desfoque.

**Amostragem por área:**

- Dá a cobertura exata: visualmente é idêntica à SSAA 16×16 e não tem a quantização em k² + 1 níveis.
- Os tons de borda são contínuos, como se vê nas retas quase horizontais, cujos degraus viram um gradiente suave.
- **Limitação:** cada primitiva é misturada ao fundo de forma independente. Onde primitivas se sobrepõem parcialmente no mesmo pixel, como no centro do leque, as coberturas são compostas como se fossem independentes: duas coberturas de 50% resultam sempre em 75%. A cobertura real da união pode ser 50%, se as duas cobrem a mesma metade do pixel (a área fica escura demais), ou 100%, se cobrem metades complementares (a área fica clara demais). Nas medições, os dois casos ocorrem em quantidades parecidas. Esse problema é conhecido como *conflation artifact*.
- A SSAA não tem esse problema, porque resolve a sobreposição amostra a amostra. Isso explica os erros máximos de 25 a 50 níveis na tabela: todos os pixels com diferença ≥ 20 ficam a menos de 5 unidades do centro do leque, onde as 16 retas se sobrepõem. Pelo mesmo motivo, duas figuras que compartilham exatamente uma aresta podem deixar uma emenda clara.

### 8.2 Custo computacional

- **Sem antialiasing** é ordens de grandeza mais rápido (0,1–0,5 ms). Cada pixel é escrito no máximo uma vez por primitiva, sem mistura de cores.
- **SSAA** custa proporcionalmente a W·H·k²:
  - de k = 2 para k = 4 o tempo multiplica por cerca de 2,7–2,9, e de k = 4 para k = 8 por cerca de 3,2–3,4. Fica próximo do fator 4 teórico, pois parte do custo é fixo;
  - em 800×600 com k = 8 são 30,7 milhões de amostras e 272 ms, com cerca de 180 MB entre a imagem grande e o buffer intermediário da redução;
  - os filtros tenda e gaussiano custam 2 a 3 vezes mais que a caixa, porque usam 2k e 3k amostras por eixo em vez de k.
- **Amostragem por área:**
  - custa da ordem de uma SSAA 2×2 (3,0 contra 2,0 ms em 200×150; 20 contra 27 ms em 800×600), mas com a qualidade de uma SSAA de k infinito;
  - em 800×600 é **4 vezes mais rápida que a SSAA 4×4** e **13 vezes mais rápida que a SSAA 8×8**;
  - quase não usa memória extra;
  - o custo depende da geometria (número de pixels tocados e de vértices por faixa), não de um parâmetro de qualidade;
  - a desvantagem é a complexidade do algoritmo, que precisa de recorte de polígonos e de geometria exata. A SSAA reaproveita o rasterizador sem nenhuma alteração.

### 8.3 Impacto da resolução

Os efeitos da resolução aparecem em três frentes:

- **O aliasing diminui com a resolução, mas não desaparece.** O erro médio sem antialiasing cai de 53 (100×75) para 25 (800×600): os degraus ficam menores em relação à cena. Mas cada borda continua sendo binária, e na tela, com zoom, os degraus continuam lá.
- **Em resolução baixa o antialiasing faz mais diferença.** Em 100×75 a SSAA 4×4 reduz o erro de 53 para 5,7 e preserva estruturas que sem AA se perdem, como a cunha fina e os discos pequenos. Em 800×600 a melhora relativa é semelhante, mas a diferença visual absoluta é menor.
- **Aumentar a resolução tem custo parecido ao da SSAA.** Renderizar sem AA em 800×600 e reduzir para 200×150 é exatamente a SSAA 4×4. Para o mesmo número de pixels finais, a SSAA "gasta" a resolução extra em qualidade de borda em vez de tamanho de imagem.
- **Escalabilidade dos custos:** de 200×150 para 800×600 (16 vezes mais pixels), a SSAA 4×4 fica cerca de 15 vezes mais lenta, proporcional ao número de amostras. A amostragem por área fica cerca de 7 vezes mais lenta: os traçados crescem só com o perímetro em pixels, linear na escala, e os preenchimentos com a área.

### 8.4 Síntese

| Critério | Sem AA | SSAA (caixa) | SSAA (ponderada) | Área exata |
|---|---|---|---|---|
| Qualidade das bordas | serrilhada | boa, melhora com k | mais suave, mais borrada | ótima (exata) |
| Detalhes subpixel | somem ou aparecem | preservados (k² + 1 níveis) | preservados, borrados | preservados (contínuo) |
| Sobreposição de primitivas | correta | correta | correta | aproximada (*conflation*) |
| Custo | mínimo | ∝ k² | 2–3× a caixa | baixo, depende da geometria |
| Memória extra | nenhuma | ∝ k² | ∝ k² | desprezível |
| Complexidade de implementação | baixa | baixa (reusa o rasterizador) | baixa | alta (recorte e área exatos) |

## 9. Conclusão

As duas técnicas eliminam o serrilhado da rasterização por amostragem pontual. Elas fazem isso substituindo a decisão binária "dentro ou fora" por uma **estimativa da área coberta** do pixel.

- A **superamostragem** estima essa área contando amostras. É simples, robusta e trata corretamente qualquer sobreposição, mas o custo de tempo e memória cresce com k².
- A **amostragem por área** calcula a mesma grandeza de forma exata e mais barata, ao preço de um algoritmo mais complexo e de imprecisões quando primitivas se sobrepõem dentro de um pixel.
- Os **filtros ponderados** mostram que antialiasing não é só "mais amostras". A escolha do filtro de reconstrução troca serrilhado por desfoque.

## Declaração de uso de IA

Em atendimento ao enunciado: este trabalho foi desenvolvido com auxílio de IA generativa, o assistente **Claude (Anthropic), por meio da ferramenta Claude Code**. A IA foi usada para:

- gerar o código-fonte da aplicação, isto é, os algoritmos de rasterização, de superamostragem e de amostragem por área, a interface e o exportador de imagens;
- gerar os testes automatizados;
- gerar o README (manual de utilização), este documento técnico e o roteiro da apresentação.

As imagens e as medições de tempo e de erro foram produzidas pela própria aplicação, executando o `BatchExport`.

_(A dupla deve completar este parágrafo, descrevendo o que revisou, testou, alterou e como verificou o funcionamento dos algoritmos.)_

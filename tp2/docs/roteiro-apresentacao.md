# Roteiro da apresentação (5 minutos)

Sugestão de divisão entre os dois integrantes (A e B). Abra a aplicação antes de começar: ela já inicia com a cena de exemplo em 200×150, com zoom 4×.

| Tempo | Quem | O que mostrar | O que falar |
|---|---|---|---|
| 0:00–0:30 | A | Janela principal | Objetivo: rasterizar retas, circunferências e polígonos e comparar o resultado sem antialiasing com duas técnicas de suavização. A cena é contínua (coordenadas do mundo) e a `Viewport` a converte para pixels em qualquer resolução. |
| 0:30–1:15 | A | Técnica **Sem antialiasing** (tecla 1). Marcar **Grade de pixels** e usar zoom 8 no leque | Amostragem pontual: o pixel é pintado só se o centro está dentro. Retas por Bresenham/DDA, preenchimento por varredura com ET/AET. Apontar os degraus, as retas do leque com espessuras aparentes diferentes e os discos pequenos virando cruzes. |
| 1:15–2:15 | B | Tecla 2 (**SSAA**). Variar **k** de 2 a 8 e trocar o **filtro** | A cena é rasterizada k vezes maior e cada pixel é a média de k × k amostras. Mais k significa mais níveis de cinza e mais custo (mostrar o tempo e as amostras no painel). Os filtros tenda e gaussiano fazem média ponderada: suavizam mais, mas borram. |
| 2:15–3:15 | B | Tecla 3 (**Amostragem por área**) | O pixel recebe a fração exata da área coberta. O polígono é recortado contra o quadrado do pixel (Sutherland–Hodgman) e a área é medida pela fórmula do laço. Equivale a uma SSAA com infinitas amostras e custa menos que a SSAA 4×4. |
| 3:15–4:00 | A | **Comparar técnicas...** e arrastar a imagem até o centro do leque | As três lado a lado na mesma região, com o tempo de cada uma. Mostrar a limitação da área: no centro do leque, onde muitas retas se sobrepõem dentro do mesmo pixel, ela difere da SSAA, ora mais clara, ora mais escura, porque compõe cada reta separadamente (*conflation*). |
| 4:00–4:30 | B | Mudar a resolução para 100×75 e depois 800×600 | Em resolução baixa, o aliasing destrói detalhes (cunha fina, discos) e o antialiasing faz mais diferença. Em resolução alta os degraus diminuem, mas não somem. O custo da SSAA cresce com W·H·k². |
| 4:30–5:00 | A | **Exportar PNG...** e a tabela do relatório | Exportação em PNG e conclusão: a SSAA é simples e robusta, mas cara; a amostragem por área é exata e barata, mas mais complexa de implementar. |

## Desenho ao vivo (opcional, se sobrar tempo)

Ligue **Preencher** no painel Desenho e, com a ferramenta **Polígono**, desenhe um triângulo bem fino. Alterne as teclas 1, 2 e 3 para mostrar o triângulo fragmentado sem AA e contínuo com AA.

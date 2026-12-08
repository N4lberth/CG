# Computação Gráfica — Trabalhos Práticos

Trabalhos práticos da disciplina de Computação Gráfica (PUC Minas), em **Java 21 + JavaFX**. Cada trabalho é um projeto Maven independente, com Maven Wrapper, testes e instalador para Windows próprios.

| Pasta | Trabalho | Conteúdo |
|---|---|---|
| [`tp1/`](tp1/README.md) | TP1 — Algoritmos da Unidade 1 | Transformações 2D, rasterização (DDA, Bresenham), recorte (Cohen-Sutherland, Liang-Barsky) e preenchimento (Boundary/Flood Fill) |
| [`tp2/`](tp2/README.md) | TP2 — Rasterizador 2D com Antialiasing | Retas, circunferências e polígonos com preenchimento por varredura; antialiasing por superamostragem e por amostragem por área; exportação PNG |

## Como executar

É necessário o **JDK 21**. Entre na pasta do trabalho e use o Maven Wrapper:

```bash
cd tp1        # ou tp2
./mvnw javafx:run        # Linux / macOS
mvnw.cmd javafx:run      # Windows
./mvnw test              # testes automatizados
```

## Estrutura

```
.
├── .github/workflows/     geração dos instaladores Windows (um workflow por trabalho)
├── tp1/                   projeto do TP1 (pom.xml, src/, packaging/, README.md)
└── tp2/                   projeto do TP2 (pom.xml, src/, docs/, packaging/, README.md)
```

Os instaladores para Windows são gerados pelo GitHub Actions: *Actions → Windows installer (TP1)* ou *Windows installer (TP2)* → *Run workflow*. Detalhes no README de cada trabalho.

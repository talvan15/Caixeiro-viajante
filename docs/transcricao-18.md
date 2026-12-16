# Transcrição do mapa de 18 vértices

Fonte: página 7, lado direito do slide **Problema – Força Bruta**, no arquivo `Aula 5 - Caxeiro Viajante-2.pdf` do IFRN, Campus Pau dos Ferros. O vértice rosa é o 1, a origem padrão. A transcrição foi comparada visualmente com a rasterização de 2.000 × 1.500 pixels:

```bash
pdftoppm -f 7 -l 7 -r 200 -png "Aula 5 - Caxeiro Viajante-2.pdf" /tmp/tsp-slide
```

## Arestas e pesos adotados

Cada linha conta as arestas do vértice à esquerda com vizinhos de número maior. As estradas são bidirecionais.

| Vértice | Vizinho (peso) |
|---|---|
| 1 | 2 (20), 8 (29), 12 (29), 13 (37) |
| 2 | 3 (25), 8 (28), 12 (39) |
| 3 | 4 (25), 8 (30), 13 (54) |
| 4 | 5 (39), 6 (32), 7 (42), 9 (23), 10 (33), 14 (56) |
| 5 | 6 (12), 7 (26), 10 (19) |
| 6 | 7 (17), 10 (35), 11 (30) |
| 7 | 11 (38) |
| 8 | 12 (25), 13 (22) |
| 9 | 10 (26), 13 (34), 14 (35), 16 (43) |
| 10 | 11 (24), 14 (30), 15 (19) |
| 11 | 15 (26), 18 (36) |
| 12 | 13 (27), 16 (43) |
| 13 | 14 (24), 16 (19) |
| 14 | 15 (20), 16 (19), 17 (17) |
| 15 | 17 (18), 18 (21) |
| 16 | 17 (26) |
| 17 | 18 (15) |

## Decisões de transcrição

| Par | Leitura | Decisão na aplicação |
|---|---|---|
| 9–14 | Traço azul visível, com vértices nas extremidades. O rótulo próximo de 56 fica ao lado de 4–14. O peso dessa ligação não está legível no slide. | Peso 35, conforme indicado pelo usuário. |
| 9–18 | Ligação direta ausente, como confirmado pelo usuário. | Sem estrada direta. Um caminho de fecho métrico pode ligar os dois por outros vértices. |

A versão embutida usa 45 estradas, incluindo a ligação 9–14. As coordenadas foram normalizadas a partir dos centros dos círculos da imagem. Com origem 1, o custo ótimo é **398** em ambos os modos.

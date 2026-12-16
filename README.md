# Operação Toca • Caixeiro Viajante em Java

Aplicação JavaFX para comparar **força bruta** e **Dijkstra adaptado** na resolução do Problema do Caixeiro Viajante (TSP). Desenvolvida para a disciplina de Estrutura de Dados Não Linear do IFRN.

O Coiote precisa sair da toca, visitar cada outro ponto exatamente uma vez e voltar à origem pelo menor custo total. Cada estrada tem um peso em quilômetros. Só é permitido percorrer as estradas desenhadas no mapa.

[Como executar](#como-executar) · [Primeira corrida](#primeira-corrida) · [Algoritmos](#algoritmos) · [Testes e medições](#testes-e-medições) · [Stack](#stack)

## Como executar

Instale o **JDK 21**, o **Apache Maven** e o **Git**. Para abrir a janela do JavaFX, use uma sessão gráfica. Na primeira execução, o Maven precisa de acesso à internet para baixar as dependências, incluindo o JavaFX.

Confira o ambiente antes de começar. A saída de `mvn -version` mostra qual JDK o Maven está usando.

```bash
java -version
mvn -version
```

Para obter a versão de desenvolvimento e iniciar a aplicação, execute os comandos abaixo.

```bash
git clone --branch develop https://github.com/talvan15/Caixeiro-viajante.git
cd Caixeiro-viajante
mvn javafx:run
```

Se já tiver o projeto localmente, abra o terminal na pasta que contém o [pom.xml](pom.xml) e execute apenas `mvn javafx:run`.

Para usar os temas opcionais Primer Light e Primer Dark do AtlantaFX, execute `mvn -Patlantafx javafx:run`.

## Primeira corrida

1. Na aba **Missão**, escolha **5 vértices**, selecione a toca **1** e mantenha o limite de **2 segundos**.
2. Abra **Corrida** e clique em **LARGAR** para executar os dois algoritmos no mesmo mapa.
3. Compare os custos. Ambos devem encontrar **15 km**. Um ciclo ótimo é `1 → 2 → 3 → 5 → 4 → 1`, com custo de `2 + 4 + 3 + 3 + 3` km.
4. Volte à **Missão**, selecione **18 vértices** e repita a corrida. Observe o custo encontrado e se o algoritmo conseguiu provar que ele é o menor possível.

| Mapa | Estradas | Ordens com origem fixa | Custo ótimo |
|---|---:|---:|---:|
| 5 vértices | 8 | 24 | 15 km |
| [18 vértices](docs/transcricao-18.md) | 45 | 355.687.428.096.000 | 398 km |

**Como interpretar o resultado:** se o tempo acabar, a melhor rota encontrada até aquele momento é uma solução parcial da busca. Mesmo que seu custo coincida com o ótimo, a execução interrompida não comprovou isso. Se nenhuma rota apareceu antes do limite, ainda pode existir um ciclo válido.

### Outros recursos

| Recurso | Como usar |
|---|---|
| Missão | Escolha o algoritmo no campo **Coiote** e clique em **Executar**. A velocidade controla a animação. O campo **Timeout (s)** limita o cálculo. |
| Gerador aleatório | Clique em **Configurar gerador** para ajustar o número de pontos, a densidade de estradas extras, a semente e os pesos. Repita os mesmos parâmetros para reproduzir um mapa. |
| Resumo | Acompanhe a explicação do Dijkstra adaptado com exemplos do mapa de cinco pontos. |
| Editor | Clique no mapa para criar pontos e arraste de um ponto a outro para definir uma estrada e seu peso. Selecione um ponto e pressione **Delete** para removê-lo. Clique em **Usar na missão** para testar o mapa. |

Use **F11** para alternar a tela cheia. Na missão, use a roda do mouse para aproximar ou afastar o mapa e arraste para mover a câmera.

## Algoritmos

### Força bruta

A [força bruta](src/main/java/org/example/algorithm/BruteForceSolver.java) fixa a origem e gera as permutações dos demais vértices. Na configuração da interface, ela monta cada ordem completa antes de verificar as estradas, inclusive a volta à origem. Se faltar uma ligação, descarta a ordem. Entre os ciclos válidos, guarda o de menor custo.

Para `n` vértices, há `(n − 1)!` ordens e até `n` trechos a conferir por ordem. O tempo no pior caso é **O(n!)**. Com 18 pontos, mesmo testando um milhão de ordens por segundo, a enumeração completa levaria mais de 11 anos.

### Dijkstra adaptado

O Dijkstra clássico calcula o menor custo da origem até cada vértice em grafos com pesos não negativos. Para o caixeiro, chegar ao ponto 2 diretamente ou passando pelo ponto 4 deixa tarefas diferentes. O custo por vértice, sozinho, perde essa informação.

O [Dijkstra adaptado](src/main/java/org/example/algorithm/AdaptedDijkstraSolver.java) registra um **estado** com o conjunto de pontos já visitados e a posição atual. A fila de prioridade processa primeiro o estado de menor custo acumulado. Veja duas chegadas ao mesmo estado no mapa de cinco pontos.

| Caminho parcial | Visitados | Posição | Custo |
|---|---|---:|---:|
| 1 → 2 → 4 → 3 | {1, 2, 3, 4} | 3 | 12 km |
| 1 → 4 → 2 → 3 | {1, 2, 3, 4} | 3 | 10 km |

Nos dois casos, falta visitar o ponto 5 e voltar ao 1. Como as continuações possíveis são idênticas, basta guardar a chegada de 10 km. Ao visitar todos os pontos, o algoritmo ainda precisa verificar a estrada de volta e somar seu peso.

A tabela de custos ocupa **O(n · 2ⁿ)** posições. Há até **O(n² · 2ⁿ)** transições possíveis, além do trabalho da fila de prioridade. A busca continua exponencial e pode atingir o limite de memória em mapas maiores.

## Testes e medições

Execute a suíte de testes na raiz do projeto.

```bash
mvn test
```

Os testes verificam custos ótimos, validade dos ciclos, cancelamento, limite de tempo e leitura e escrita de grafos. Também comparam os algoritmos exatos com uma implementação independente de programação dinâmica.

Para medir os dois algoritmos sem abrir a interface gráfica, execute os comandos abaixo.

```bash
mvn compile
java -cp target/classes org.example.util.Measurements
```

O programa usa a toca 1 e um limite de dois segundos por execução. Na saída, `OPTIMAL` indica ótimo comprovado e `TIMEOUT` indica tempo esgotado. O campo `rotas` conta ordens testadas na força bruta e ciclos avaliados no Dijkstra adaptado. Os tempos variam conforme a máquina.

## Stack

| Tecnologia | Uso |
|---|---|
| Java 21 | Modelagem de grafos, algoritmos e execução concorrente |
| JavaFX 21.0.5 e CSS | Interface, mapas e animações |
| Apache Maven | Compilação, dependências, execução e testes |
| JUnit Jupiter 5.11.4 | Testes automatizados |
| Gson 2.13.2 | Serialização de grafos na camada de dados |
| AtlantaFX 2.0.1 | Temas opcionais da interface |

## Estrutura do projeto

```text
src/main/java/org/example/
├── Main.java       Ponto de entrada da aplicação
├── algorithm/      Algoritmos, fila de estados e eventos da busca
├── data/           Exemplos, gerador e persistência de grafos
├── model/          Vértices, arestas e grafo
├── ui/             Telas, controles e desenhos
└── util/           Medições e efeitos sonoros

src/main/resources/ Estilos da interface
src/test/java/      Testes automatizados
docs/               Transcrição do mapa de 18 vértices
```

## Solução de problemas

| Sintoma | O que verificar |
|---|---|
| `release version 21 not supported` | Confira `mvn -version` e ajuste `JAVA_HOME` para apontar para o JDK 21. |
| `Unable to open DISPLAY` | Abra a aplicação em uma sessão gráfica. Em um terminal sem tela, use os testes ou as medições. |
| O mapa aleatório não tem ciclo | Um grafo conectado pode não ter um ciclo que visite todos os pontos exatamente uma vez. Tente aumentar a densidade ou mudar a semente. |

## Licença

Projeto distribuído sob a [licença MIT](LICENSE).

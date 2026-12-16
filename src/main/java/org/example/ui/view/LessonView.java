package org.example.ui.view;

import javafx.scene.layout.VBox;

import static org.example.ui.view.Controls.*;

/** Resumo para projeção com os passos da busca. */
public final class LessonView extends VBox {
    public LessonView() {
        super(14);
        getStyleClass().add("screen");
        getChildren().setAll(label("Resumo da aula", "page-title"),
                section("O desafio", "Saia da toca, visite cada outro ponto uma única vez e volte à toca pelo menor custo total."),
                section("Força bruta", "Fixe a origem, gere uma ordem completa e confira todas as ligações, inclusive a volta. Repita para cada ordem. São 4! = 24 tentativas com 5 pontos e 17! ≈ 356 trilhões com 18."),
                section("Por que o Dijkstra clássico não basta?", "Ele calcula o menor custo da origem até cada ponto. Chegar ao ponto 2 por 1 → 2 custa 2 km. Chegar por 1 → 4 → 2 custa 6 km, mas já inclui o ponto 4. Para o caixeiro, essa diferença importa."),
                section("1 · O que é um estado?", "Anote os pontos visitados e a posição atual. A rota 1 → 4 → 2 gera o estado ({1, 2, 4}, 2). O custo de 6 km fica associado a ele."),
                section("2 · Como escolher o próximo estado?", "A fila guarda várias rotas parciais. Retire a de menor custo acumulado e tente cada vizinho ainda não visitado. Depois consulte a fila inteira de novo."),
                section("3 · Quando descartar uma rota?", "1 → 2 → 4 → 3 custa 12 km. Já 1 → 4 → 2 → 3 custa 10 km. Ambas terminam em 3 e só falta visitar 5 e voltar a 1. Como a continuação é igual, guarde apenas o custo 10."),
                section("4 · Como fechar o ciclo?", "Some a volta à origem. Se faltar essa estrada, descarte a ordem. O melhor ciclo custa 15 km: 1 → 2 → 3 → 5 → 4 → 1. Com pesos não negativos, a busca termina quando nenhum estado pendente pode melhorar esse total."));
    }

    private VBox section(String title, String description) {
        return card(label(title, "section-title"), label(description, "description"));
    }

}

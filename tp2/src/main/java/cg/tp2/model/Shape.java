package cg.tp2.model;

import java.util.List;

/**
 * Primitiva geométrica da cena: reta, polígono ou circunferência.
 *
 * A interface é {@code sealed}: o compilador garante que todos os
 * renderizadores tratem os três tipos.
 */
public sealed interface Shape permits Line, Polygon, Circle {

    Style style();

    /** Mesma figura com outra aparência (as figuras são imutáveis). */
    Shape withStyle(Style style);

    /** Só figuras fechadas podem ser preenchidas. */
    default boolean isClosed() {
        return true;
    }

    /** Pontos de controle, usados para destacar a figura selecionada. */
    List<Point> controlPoints();
}

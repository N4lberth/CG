package cg.tp2.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lista ordenada das primitivas: as que vêm depois são desenhadas por cima
 * (algoritmo do pintor). É a "fonte da verdade": a imagem é sempre
 * recalculada a partir daqui, em qualquer resolução e modo de antialiasing.
 */
public class Scene {

    /** Largura e altura da janela do mundo (coordenadas da cena). */
    public static final double WORLD_WIDTH = 400;
    public static final double WORLD_HEIGHT = 300;

    private final List<Shape> shapes = new ArrayList<>();

    public void add(Shape shape) {
        shapes.add(shape);
    }

    public void remove(Shape shape) {
        shapes.remove(shape);
    }

    public void replace(Shape original, Shape replacement) {
        int index = shapes.indexOf(original);
        if (index >= 0) {
            shapes.set(index, replacement);
        }
    }

    /** Remove a última figura adicionada. */
    public void undo() {
        if (!shapes.isEmpty()) {
            shapes.remove(shapes.size() - 1);
        }
    }

    public void clear() {
        shapes.clear();
    }

    public void setAll(List<Shape> newShapes) {
        shapes.clear();
        shapes.addAll(newShapes);
    }

    public List<Shape> shapes() {
        return Collections.unmodifiableList(shapes);
    }
}

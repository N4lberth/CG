package cg.tp2.ui;

import cg.tp2.model.Shape;
import cg.tp2.model.Style;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Painel "Figuras": lista das primitivas da cena (na ordem de desenho).
 * Selecionar um item destaca a figura; os botões removem a figura, ligam ou
 * desligam o preenchimento ou aplicam a aparência do painel "Desenho".
 */
public class ShapesPanel extends TitledPane {

    private final ListView<Shape> list = new ListView<>();
    private boolean updating;

    public ShapesPanel(Editor editor, StylePanel stylePanel) {
        list.setPrefHeight(150);

        editor.addSceneListener(() -> refresh(editor));
        list.getSelectionModel().selectedItemProperty().addListener((obs, old, shape) -> {
            if (!updating) {
                editor.select(shape);
            }
        });

        Button remove = new Button("Remover");
        remove.setOnAction(e -> editor.removeSelected());

        Button toggleFill = new Button("Preencher / esvaziar");
        toggleFill.setOnAction(e -> {
            Shape s = editor.selected();
            if (s != null && s.isClosed()) {
                editor.restyleSelected(s.style().withFilled(!s.style().filled()));
            }
        });

        Button applyStyle = new Button("Aplicar estilo");
        applyStyle.setOnAction(e -> {
            Style style = stylePanel.currentStyle();
            Shape s = editor.selected();
            if (s != null) {
                editor.restyleSelected(s.isClosed() ? style : style.withStroked(true));
            }
        });

        HBox buttons = new HBox(6, remove, toggleFill, applyStyle);
        for (Button b : new Button[] {remove, toggleFill, applyStyle}) {
            b.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(b, Priority.ALWAYS);
            b.disableProperty().bind(list.getSelectionModel().selectedItemProperty().isNull());
        }

        setText("Figuras da cena");
        setContent(new VBox(6, list, buttons));
        setCollapsible(false);
    }

    /** Recarrega a lista mantendo a seleção do editor. */
    private void refresh(Editor editor) {
        updating = true;
        list.getItems().setAll(editor.shapes());
        if (editor.selected() != null) {
            int index = editor.shapes().indexOf(editor.selected());
            list.getSelectionModel().select(index);
        } else {
            list.getSelectionModel().clearSelection();
        }
        updating = false;
    }

    /** Sincroniza a lista quando a seleção vem do clique na área de desenho. */
    public void syncSelection(Shape shape) {
        updating = true;
        if (shape == null) {
            list.getSelectionModel().clearSelection();
        } else {
            list.getSelectionModel().select(shape);
            list.scrollTo(shape);
        }
        updating = false;
    }
}

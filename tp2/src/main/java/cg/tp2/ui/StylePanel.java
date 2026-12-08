package cg.tp2.ui;

import cg.tp2.model.Style;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/**
 * Painel "Desenho": aparência das próximas figuras (contorno e preenchimento).
 * Por padrão: traçado preto sobre fundo branco, como pede o enunciado.
 */
public class StylePanel extends TitledPane {

    private final CheckBox strokeCheck = new CheckBox("Contorno");
    private final ColorPicker strokeColor = new ColorPicker(Color.BLACK);
    private final CheckBox fillCheck = new CheckBox("Preencher (polígono e circunferência)");
    private final ColorPicker fillColor = new ColorPicker(Color.web("#9E9E9E"));

    public StylePanel(Editor editor) {
        strokeCheck.setSelected(true);
        strokeColor.setMaxWidth(Double.MAX_VALUE);
        fillColor.setMaxWidth(Double.MAX_VALUE);
        fillCheck.setWrapText(true);

        Runnable update = () -> {
            editor.setCurrentStyle(currentStyle());
            fillColor.setDisable(!fillCheck.isSelected());
            strokeColor.setDisable(!strokeCheck.isSelected());
        };
        strokeCheck.setOnAction(e -> update.run());
        strokeColor.setOnAction(e -> update.run());
        fillCheck.setOnAction(e -> update.run());
        fillColor.setOnAction(e -> update.run());
        update.run();

        Label note = new Label("Retas são sempre desenhadas com contorno. Sem contorno nem "
                + "preenchimento, a figura fechada fica invisível.");
        note.getStyleClass().add("note");
        note.setWrapText(true);

        setText("Desenho (próximas figuras)");
        setContent(new VBox(6, strokeCheck, strokeColor, fillCheck, fillColor, note));
        setCollapsible(false);
    }

    public Style currentStyle() {
        return new Style(strokeCheck.isSelected(), ColorUtil.toArgb(strokeColor.getValue()),
                fillCheck.isSelected(), ColorUtil.toArgb(fillColor.getValue()));
    }
}

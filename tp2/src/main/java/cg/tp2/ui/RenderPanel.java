package cg.tp2.ui;

import cg.tp2.algorithms.antialiasing.DownsampleFilter;
import cg.tp2.model.LineAlgorithm;
import cg.tp2.render.AntialiasingMode;
import cg.tp2.render.RenderSettings;
import java.util.function.IntConsumer;
import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/**
 * Painel "Renderização": resolução da imagem, técnica de antialiasing e os
 * parâmetros de cada técnica. Qualquer alteração renderiza a cena de novo.
 */
public class RenderPanel extends TitledPane {

    private static final String[] PRESETS = {"100 × 75", "200 × 150", "400 × 300", "800 × 600", "1600 × 1200"};

    private final Editor editor;
    private final IntConsumer onResolutionChanged;

    private final ComboBox<String> presetBox = new ComboBox<>();
    private final Spinner<Integer> widthSpinner;
    private final Spinner<Integer> heightSpinner;
    private final ToggleGroup modeGroup = new ToggleGroup();
    private final Spinner<Integer> factorSpinner;
    private final ComboBox<DownsampleFilter> filterBox = new ComboBox<>();
    private final Spinner<Double> strokeSpinner;
    private final ComboBox<LineAlgorithm> lineAlgorithmBox = new ComboBox<>();
    private boolean updating;

    /**
     * @param onResolutionChanged chamado com a nova largura (para a janela ajustar o zoom)
     */
    public RenderPanel(Editor editor, IntConsumer onResolutionChanged) {
        this.editor = editor;
        this.onResolutionChanged = onResolutionChanged;
        RenderSettings s = editor.settings();

        // ----- resolução -----
        presetBox.getItems().addAll(PRESETS);
        presetBox.setPromptText("Predefinições");
        presetBox.setMaxWidth(Double.MAX_VALUE);
        widthSpinner = Controls.intSpinner(16, RenderSettings.MAX_SIZE, s.width(), 10);
        heightSpinner = Controls.intSpinner(12, RenderSettings.MAX_SIZE, s.height(), 10);
        presetBox.setOnAction(e -> {
            String preset = presetBox.getValue();
            if (preset != null) {
                String[] parts = preset.split(" × ");
                updating = true;
                widthSpinner.getValueFactory().setValue(Integer.parseInt(parts[0]));
                heightSpinner.getValueFactory().setValue(Integer.parseInt(parts[1]));
                updating = false;
                apply();
            }
        });
        widthSpinner.valueProperty().addListener((o, a, b) -> applyIfIdle());
        heightSpinner.valueProperty().addListener((o, a, b) -> applyIfIdle());

        GridPane resolution = new GridPane();
        resolution.setHgap(6);
        resolution.setVgap(4);
        resolution.addRow(0, new Label("Largura"), widthSpinner);
        resolution.addRow(1, new Label("Altura"), heightSpinner);

        // ----- técnica -----
        VBox modes = new VBox(4);
        for (AntialiasingMode mode : AntialiasingMode.values()) {
            RadioButton radio = new RadioButton(mode.toString());
            radio.setToggleGroup(modeGroup);
            radio.setUserData(mode);
            radio.setSelected(mode == s.mode());
            modes.getChildren().add(radio);
        }
        modeGroup.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null) {
                modeGroup.selectToggle(old);
            } else {
                applyIfIdle();
            }
        });

        // ----- parâmetros da superamostragem -----
        factorSpinner = Controls.intSpinner(2, RenderSettings.MAX_FACTOR, s.factor(), 1);
        factorSpinner.valueProperty().addListener((o, a, b) -> applyIfIdle());
        filterBox.getItems().addAll(DownsampleFilter.values());
        filterBox.setValue(s.filter());
        filterBox.setMaxWidth(Double.MAX_VALUE);
        filterBox.setOnAction(e -> applyIfIdle());
        Label samplesNote = new Label();
        samplesNote.getStyleClass().add("note");
        samplesNote.textProperty().bind(factorSpinner.valueProperty().asString()
                .concat(" × ").concat(factorSpinner.valueProperty().asString())
                .concat(" amostras por pixel (grade regular)"));
        VBox ssaaBox = new VBox(4, new Label("Fator k (amostras por eixo)"), factorSpinner, samplesNote,
                new Label("Filtro de redução"), filterBox);
        ssaaBox.setPadding(new Insets(0, 0, 0, 14));

        // ----- traçado -----
        strokeSpinner = Controls.doubleSpinner(0.25, 10, s.strokeWidth(), 0.25);
        strokeSpinner.valueProperty().addListener((o, a, b) -> applyIfIdle());
        lineAlgorithmBox.getItems().addAll(LineAlgorithm.values());
        lineAlgorithmBox.setValue(s.lineAlgorithm());
        lineAlgorithmBox.setMaxWidth(Double.MAX_VALUE);
        lineAlgorithmBox.setOnAction(e -> applyIfIdle());
        Label lineNote = new Label("Sem antialiasing, traçados de espessura ≤ 1 usam DDA/Bresenham; "
                + "os demais casos usam a região do traçado preenchida por varredura.");
        lineNote.getStyleClass().add("note");
        lineNote.setWrapText(true);

        // Parâmetros só habilitados para a técnica que os usa
        ssaaBox.disableProperty().bind(modeGroup.selectedToggleProperty().isNotEqualTo(toggleOf(AntialiasingMode.SUPERSAMPLING)));
        lineAlgorithmBox.disableProperty().bind(modeGroup.selectedToggleProperty().isNotEqualTo(toggleOf(AntialiasingMode.NONE)));

        Label info = new Label();
        info.textProperty().bind(editor.renderInfoTextProperty());
        info.setWrapText(true);
        info.getStyleClass().add("render-info");

        VBox content = new VBox(6,
                bold("Resolução da imagem (pixels)"), presetBox, resolution,
                bold("Técnica"), modes, ssaaBox,
                bold("Traçado"), new Label("Espessura (pixels)"), strokeSpinner,
                new Label("Algoritmo de reta (sem AA)"), lineAlgorithmBox, lineNote,
                bold("Última renderização"), info);

        setText("Renderização");
        setContent(content);
        setCollapsible(false);
    }

    private javafx.scene.control.Toggle toggleOf(AntialiasingMode mode) {
        return modeGroup.getToggles().stream().filter(t -> t.getUserData() == mode).findFirst().orElseThrow();
    }

    private static Label bold(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section");
        return label;
    }

    private void applyIfIdle() {
        if (!updating) {
            apply();
        }
    }

    /** Monta os parâmetros a partir dos controles e renderiza. Se forem rejeitados, restaura os controles. */
    private void apply() {
        RenderSettings previous = editor.settings();
        RenderSettings next = new RenderSettings(
                Controls.valueOf(widthSpinner),
                Controls.valueOf(heightSpinner),
                (AntialiasingMode) modeGroup.getSelectedToggle().getUserData(),
                Controls.valueOf(factorSpinner),
                filterBox.getValue(),
                Controls.valueOf(strokeSpinner),
                lineAlgorithmBox.getValue());
        if (next.equals(previous)) {
            return;
        }
        if (editor.setSettings(next)) {
            if (next.width() != previous.width() || next.height() != previous.height()) {
                onResolutionChanged.accept(next.width());
            }
        } else {
            showSettings(editor.settings());
        }
    }

    /** Atualiza os controles sem disparar nova renderização. */
    private void showSettings(RenderSettings s) {
        updating = true;
        widthSpinner.getValueFactory().setValue(s.width());
        heightSpinner.getValueFactory().setValue(s.height());
        modeGroup.selectToggle(toggleOf(s.mode()));
        factorSpinner.getValueFactory().setValue(s.factor());
        filterBox.setValue(s.filter());
        strokeSpinner.getValueFactory().setValue(s.strokeWidth());
        lineAlgorithmBox.setValue(s.lineAlgorithm());
        updating = false;
    }

    /** Troca só a técnica (atalhos do teclado / barra superior). */
    public void selectMode(AntialiasingMode mode) {
        modeGroup.selectToggle(toggleOf(mode));
    }
}

package cg.tp2.ui;

import cg.tp2.BatchExport;
import cg.tp2.io.PngWriter;
import cg.tp2.render.AntialiasingMode;
import cg.tp2.render.RenderResult;
import cg.tp2.ui.tools.CircleTool;
import cg.tp2.ui.tools.LineTool;
import cg.tp2.ui.tools.PolygonTool;
import cg.tp2.ui.tools.SelectTool;
import cg.tp2.ui.tools.Tool;
import java.io.File;
import java.io.IOException;
import java.util.List;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * Janela principal: barra de ferramentas (topo), imagem gerada (centro),
 * painéis de desenho, figuras e renderização (direita) e barra de status (base).
 */
public class MainWindow {

    private static final int DEFAULT_ZOOM = 4;
    /** Largura aproximada, em pixels da tela, usada para escolher o zoom ao trocar de resolução. */
    private static final int TARGET_DISPLAY_WIDTH = 800;

    private final Stage stage;
    private final ImageCanvas canvas = new ImageCanvas();
    private final Editor editor = new Editor(canvas);
    private final ComboBox<Integer> zoomBox = new ComboBox<>();
    private final CheckBox exportZoomed = new CheckBox("Exportar ampliada (zoom da tela)");
    private RenderPanel renderPanel;

    public MainWindow(Stage stage) {
        this.stage = stage;
        canvas.setZoom(DEFAULT_ZOOM);

        Tool lineTool = new LineTool(editor);
        List<Tool> tools = List.of(
                new SelectTool(editor),
                lineTool,
                new PolygonTool(editor),
                new CircleTool(editor));

        BorderPane root = new BorderPane();
        root.setTop(createToolBar(tools, lineTool));
        root.setCenter(createDrawingArea());
        root.setRight(createSidePanel());
        root.setBottom(createStatusBar());

        editor.loadSampleScene();

        Scene fxScene = new Scene(root, 1240, 820);
        fxScene.getStylesheets().add(getClass().getResource("/cg/tp2/style.css").toExternalForm());
        // Atalhos: 1, 2, 3 trocam a técnica (útil na apresentação)
        fxScene.setOnKeyPressed(e -> {
            if (e.getTarget() instanceof javafx.scene.control.TextInputControl) {
                return;
            }
            if (e.getCode() == KeyCode.DIGIT1) {
                renderPanel.selectMode(AntialiasingMode.NONE);
            } else if (e.getCode() == KeyCode.DIGIT2) {
                renderPanel.selectMode(AntialiasingMode.SUPERSAMPLING);
            } else if (e.getCode() == KeyCode.DIGIT3) {
                renderPanel.selectMode(AntialiasingMode.AREA);
            } else if (e.getCode() == KeyCode.DELETE) {
                editor.removeSelected();
            } else if (e.getCode() == KeyCode.Z && e.isShortcutDown()) {
                editor.undo();
            }
        });
        stage.setTitle("CG TP2 — Rasterizador 2D com Antialiasing");
        stage.setScene(fxScene);
    }

    public void show() {
        stage.show();
    }

    private Node createToolBar(List<Tool> tools, Tool initialTool) {
        HBox toolButtons = new HBox(4);
        ToggleGroup group = new ToggleGroup();
        ToggleButton initialButton = null;
        for (Tool tool : tools) {
            ToggleButton button = new ToggleButton(tool.name());
            button.setToggleGroup(group);
            button.setUserData(tool);
            toolButtons.getChildren().add(button);
            if (tool == initialTool) {
                initialButton = button;
            }
        }
        group.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {
                group.selectToggle(oldToggle); // impede ficar sem ferramenta
            } else {
                editor.setActiveTool((Tool) newToggle.getUserData());
            }
        });
        group.selectToggle(initialButton);

        Button undo = new Button("Desfazer");
        undo.setOnAction(e -> editor.undo());
        Button clear = new Button("Limpar");
        clear.setOnAction(e -> editor.clear());
        Button sample = new Button("Cena de exemplo");
        sample.setOnAction(e -> editor.loadSampleScene());
        HBox sceneButtons = new HBox(4, undo, clear, sample);

        zoomBox.getItems().addAll(1, 2, 3, 4, 6, 8, 12, 16);
        zoomBox.setValue(DEFAULT_ZOOM);
        zoomBox.setOnAction(e -> canvas.setZoom(zoomBox.getValue()));
        CheckBox grid = new CheckBox("Grade de pixels");
        grid.setOnAction(e -> canvas.setShowGrid(grid.isSelected()));
        HBox view = new HBox(8, new Label("Zoom:"), zoomBox, grid);
        view.setAlignment(Pos.CENTER_LEFT);

        Button export = new Button("Exportar PNG...");
        export.getStyleClass().add("accent");
        export.setOnAction(e -> exportPng());
        Button compare = new Button("Comparar técnicas...");
        compare.setOnAction(e -> new CompareWindow(editor, stage).show());
        HBox output = new HBox(6, export, compare);

        FlowPane bar = new FlowPane(14, 6, toolButtons, new Separator(), sceneButtons, view, output);
        bar.getStyleClass().add("top-bar");
        return bar;
    }

    private ScrollPane createDrawingArea() {
        StackPane holder = new StackPane(canvas);
        holder.getStyleClass().add("drawing-holder");
        ScrollPane scroll = new ScrollPane(holder);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setPrefViewportWidth(820);
        scroll.setPrefViewportHeight(620);
        return scroll;
    }

    private Node createSidePanel() {
        StylePanel stylePanel = new StylePanel(editor);
        ShapesPanel shapesPanel = new ShapesPanel(editor, stylePanel);
        editor.addSelectionListener(shapesPanel::syncSelection);
        renderPanel = new RenderPanel(editor, this::fitZoom);

        VBox panel = new VBox(10, renderPanel, stylePanel, shapesPanel, exportZoomed);
        panel.getStyleClass().add("side-panel");

        ScrollPane scroll = new ScrollPane(panel);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefWidth(330);
        scroll.setPrefViewportHeight(300);
        return scroll;
    }

    /** Escolhe o maior zoom que mantém a imagem com cerca de 800 pixels de largura na tela. */
    private void fitZoom(int imageWidth) {
        int wanted = Math.max(1, TARGET_DISPLAY_WIDTH / imageWidth);
        int best = 1;
        for (int z : zoomBox.getItems()) {
            if (z <= wanted) {
                best = z;
            }
        }
        zoomBox.setValue(best);
        canvas.setZoom(best);
    }

    private void exportPng() {
        RenderResult result = editor.lastResult();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exportar imagem");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Imagem PNG", "*.png"));
        chooser.setInitialFileName(BatchExport.fileName(result.settings()));
        File file = chooser.showSaveDialog(stage);
        if (file == null) {
            return;
        }
        if (!file.getName().toLowerCase().endsWith(".png")) {
            file = new File(file.getParentFile(), file.getName() + ".png");
        }
        try {
            int zoom = exportZoomed.isSelected() ? canvas.zoom() : 1;
            PngWriter.write(PngWriter.enlarge(result.image(), zoom), file);
        } catch (IOException e) {
            Controls.warn("Falha ao exportar", e.getMessage());
        }
    }

    private HBox createStatusBar() {
        Label coordinates = new Label();
        coordinates.textProperty().bind(editor.coordinatesTextProperty());
        Label hint = new Label();
        hint.textProperty().bind(editor.hintTextProperty());
        hint.getStyleClass().add("hint");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox status = new HBox(16, hint, spacer, coordinates);
        status.getStyleClass().add("status-bar");
        status.setAlignment(Pos.CENTER_LEFT);
        return status;
    }
}

package cg.tp2.ui;

import cg.tp2.BatchExport;
import cg.tp2.io.PngWriter;
import cg.tp2.render.AntialiasingMode;
import cg.tp2.render.RenderResult;
import cg.tp2.render.RenderSettings;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import javafx.stage.Window;

/**
 * Janela de comparação: a MESMA cena, na mesma resolução, gerada sem
 * antialiasing, com superamostragem e com amostragem por área, lado a lado.
 * Mostra o tempo e o número de amostras de cada técnica. As barras de
 * rolagem são sincronizadas, para comparar a mesma região ampliada.
 */
public class CompareWindow {

    private final Editor editor;
    private final Stage stage = new Stage();
    private final HBox panels = new HBox(12);
    private final ComboBox<Integer> zoomBox = new ComboBox<>();
    private final List<ImageCanvas> canvases = new ArrayList<>();
    private final List<RenderResult> results = new ArrayList<>();

    public CompareWindow(Editor editor, Window owner) {
        this.editor = editor;
        stage.initOwner(owner);
        stage.setTitle("Comparação das técnicas");

        zoomBox.getItems().addAll(1, 2, 3, 4, 6, 8, 12, 16);
        zoomBox.setOnAction(e -> canvases.forEach(c -> c.setZoom(zoomBox.getValue())));

        Button refresh = new Button("Atualizar");
        refresh.setOnAction(e -> build());
        Button export = new Button("Exportar as 3 imagens (PNG)...");
        export.setOnAction(e -> exportAll());

        Label note = new Label("Usa a resolução e os parâmetros do painel Renderização.");
        note.getStyleClass().add("note");
        HBox bar = new HBox(10, new Label("Zoom:"), zoomBox, refresh, export, note);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("top-bar");

        BorderPane root = new BorderPane(panels);
        root.setTop(bar);
        panels.setPadding(new Insets(10));
        Scene scene = new Scene(root, 1300, 620);
        scene.getStylesheets().add(getClass().getResource("/cg/tp2/style.css").toExternalForm());
        stage.setScene(scene);
    }

    public void show() {
        build();
        stage.show();
        stage.toFront();
    }

    private void build() {
        RenderSettings base = editor.settings();
        List<RenderSettings> configs = List.of(
                base.withMode(AntialiasingMode.NONE),
                base.withMode(AntialiasingMode.SUPERSAMPLING),
                base.withMode(AntialiasingMode.AREA));

        results.clear();
        canvases.clear();
        panels.getChildren().clear();
        int zoom = Math.max(1, Math.min(16, 400 / base.width()));
        zoomBox.setValue(zoom);

        List<ScrollPane> scrolls = new ArrayList<>();
        for (RenderSettings settings : configs) {
            RenderResult result;
            try {
                result = editor.renderWith(settings);
            } catch (IllegalArgumentException | OutOfMemoryError e) {
                panels.getChildren().add(new Label(settings.mode() + ": " + e.getMessage()));
                continue;
            }
            results.add(result);
            ImageCanvas canvas = new ImageCanvas();
            canvas.show(result.image(), null);
            canvas.setZoom(zoom);
            canvases.add(canvas);

            Label title = new Label(settings.describe());
            title.getStyleClass().add("section");
            Label cost = new Label(String.format("%.2f ms  |  %,d amostras", result.millis(), result.samples()));
            ScrollPane scroll = new ScrollPane(canvas);
            scroll.setPannable(true);
            VBox.setVgrow(scroll, Priority.ALWAYS);
            scrolls.add(scroll);

            VBox column = new VBox(4, title, cost, scroll);
            HBox.setHgrow(column, Priority.ALWAYS);
            column.setMaxWidth(Double.MAX_VALUE);
            panels.getChildren().add(column);
        }
        // Rolagem sincronizada: arrastar uma imagem move as outras
        for (int i = 1; i < scrolls.size(); i++) {
            scrolls.get(i).hvalueProperty().bindBidirectional(scrolls.get(0).hvalueProperty());
            scrolls.get(i).vvalueProperty().bindBidirectional(scrolls.get(0).vvalueProperty());
        }
    }

    private void exportAll() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Pasta para as imagens");
        File dir = chooser.showDialog(stage);
        if (dir == null) {
            return;
        }
        try {
            List<String> names = new ArrayList<>();
            for (RenderResult result : results) {
                String name = BatchExport.fileName(result.settings());
                PngWriter.write(result.image(), new File(dir, name));
                names.add(name);
            }
            Controls.info("Imagens exportadas", String.join("\n", names) + "\n\nem " + dir);
        } catch (IOException e) {
            Controls.warn("Falha ao exportar", e.getMessage());
        }
    }
}

package cg.tp2.ui;

import cg.tp2.model.LineAlgorithm;
import cg.tp2.model.Point;
import cg.tp2.model.SampleScene;
import cg.tp2.model.Scene;
import cg.tp2.model.Shape;
import cg.tp2.model.Style;
import cg.tp2.raster.RasterImage;
import cg.tp2.raster.Viewport;
import cg.tp2.render.AliasedRasterizer;
import cg.tp2.render.RenderResult;
import cg.tp2.render.RenderSettings;
import cg.tp2.render.SceneRenderer;
import cg.tp2.ui.tools.Tool;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

/**
 * Coordena a cena, os parâmetros de renderização, a ferramenta ativa e a tela.
 *
 * Fluxo de um clique:
 * mouse → ImageCanvas (tela → dispositivo) → Viewport (dispositivo → mundo)
 * → ferramenta ativa → Scene → SceneRenderer (técnica escolhida) → ImageCanvas.
 *
 * A sobreposição (pré-visualização das ferramentas e destaque da figura
 * selecionada) é desenhada numa matriz separada, transparente, com os
 * algoritmos de 1 pixel; ela nunca entra na imagem exportada.
 */
public class Editor {

    private static final int PREVIEW_COLOR = 0xFF1E88E5;
    private static final int SELECTION_COLOR = 0xFFFF6D00;

    private final Scene scene = new Scene();
    private final SceneRenderer renderer = new SceneRenderer();
    private final AliasedRasterizer overlayRasterizer = new AliasedRasterizer();
    private final ImageCanvas canvas;

    private final ReadOnlyStringWrapper coordinatesText = new ReadOnlyStringWrapper("");
    private final ReadOnlyStringWrapper hintText = new ReadOnlyStringWrapper("");
    private final ReadOnlyStringWrapper renderInfoText = new ReadOnlyStringWrapper("");
    private final List<Runnable> sceneListeners = new ArrayList<>();
    private final List<Consumer<Shape>> selectionListeners = new ArrayList<>();

    private RenderSettings settings = RenderSettings.defaults();
    private RenderResult lastResult;
    private RasterImage overlay;
    private Tool activeTool;
    private Shape selected;
    private Style currentStyle = Style.DEFAULT;

    public Editor(ImageCanvas canvas) {
        this.canvas = canvas;
        registerMouseHandlers();
    }

    // ---------- cena ----------

    public void addShape(Shape shape) {
        scene.add(shape);
        sceneChanged();
    }

    public void removeSelected() {
        if (selected != null) {
            scene.remove(selected);
            selected = null;
            sceneChanged();
        }
    }

    /** Troca a aparência da figura selecionada (ex.: ligar o preenchimento). */
    public void restyleSelected(Style style) {
        if (selected != null) {
            Shape replacement = selected.withStyle(style);
            scene.replace(selected, replacement);
            selected = replacement;
            sceneChanged();
        }
    }

    public void undo() {
        scene.undo();
        if (selected != null && !scene.shapes().contains(selected)) {
            selected = null;
        }
        sceneChanged();
    }

    public void clear() {
        if (activeTool != null) {
            activeTool.reset();
        }
        scene.clear();
        selected = null;
        sceneChanged();
    }

    public void loadSampleScene() {
        scene.setAll(SampleScene.create());
        selected = null;
        sceneChanged();
    }

    public List<Shape> shapes() {
        return scene.shapes();
    }

    public void select(Shape shape) {
        selected = shape;
        refreshOverlay();
        selectionListeners.forEach(listener -> listener.accept(shape));
    }

    public void addSelectionListener(Consumer<Shape> listener) {
        selectionListeners.add(listener);
    }

    public Shape selected() {
        return selected;
    }

    private void sceneChanged() {
        rerender();
        sceneListeners.forEach(Runnable::run);
    }

    public void addSceneListener(Runnable listener) {
        sceneListeners.add(listener);
    }

    // ---------- renderização ----------

    /**
     * Troca os parâmetros e renderiza de novo. Se a renderização falhar
     * (ex.: superamostragem grande demais), mantém os parâmetros anteriores.
     *
     * @return falso se os novos parâmetros foram rejeitados
     */
    public boolean setSettings(RenderSettings newSettings) {
        RenderSettings previous = settings;
        settings = newSettings;
        try {
            rerender();
            return true;
        } catch (IllegalArgumentException | OutOfMemoryError e) {
            settings = previous;
            rerender();
            Controls.warn("Não foi possível renderizar", e instanceof OutOfMemoryError
                    ? "Memória insuficiente. Reduza a resolução ou o fator de superamostragem."
                    : e.getMessage());
            return false;
        }
    }

    public RenderSettings settings() {
        return settings;
    }

    /** Recalcula a imagem inteira a partir da cena com a técnica atual. */
    public void rerender() {
        lastResult = renderer.render(scene.shapes(), settings);
        overlay = new RasterImage(settings.width(), settings.height(), RasterImage.TRANSPARENT);
        renderInfoText.set(String.format("%s  |  %.2f ms  |  %,d amostras",
                settings.describe(), lastResult.millis(), lastResult.samples()));
        canvas.show(lastResult.image(), overlay);
        refreshOverlay();
    }

    /** Renderiza a cena atual com outros parâmetros, sem alterar a tela (janela de comparação). */
    public RenderResult renderWith(RenderSettings other) {
        return renderer.render(scene.shapes(), other);
    }

    public RenderResult lastResult() {
        return lastResult;
    }

    private Viewport viewport() {
        return new Viewport(settings.width(), settings.height());
    }

    /** Redesenha a pré-visualização e o destaque da seleção. */
    private void refreshOverlay() {
        if (overlay == null) {
            return;
        }
        overlay.fill(RasterImage.TRANSPARENT);
        Viewport viewport = viewport();
        if (selected != null) {
            overlayRasterizer.drawThin(selected, viewport, overlay, SELECTION_COLOR, LineAlgorithm.BRESENHAM);
            for (Point p : selected.controlPoints()) {
                Point d = viewport.toDevice(p);
                int cx = (int) Math.floor(d.x());
                int cy = (int) Math.floor(d.y());
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        overlay.set(cx + dx, cy + dy, SELECTION_COLOR);
                    }
                }
            }
        }
        if (activeTool != null) {
            for (Shape shape : activeTool.preview()) {
                overlayRasterizer.drawThin(shape, viewport, overlay, PREVIEW_COLOR, LineAlgorithm.BRESENHAM);
            }
            hintText.set(activeTool.hint());
        }
        canvas.setOverlay(overlay);
    }

    // ---------- ferramentas ----------

    public void setActiveTool(Tool tool) {
        if (activeTool != null) {
            activeTool.reset();
        }
        activeTool = tool;
        refreshOverlay();
    }

    public Style currentStyle() {
        return currentStyle;
    }

    public void setCurrentStyle(Style style) {
        this.currentStyle = style;
    }

    /** Distância, em unidades do mundo, equivalente a {@code pixels} pixels da tela. */
    public double screenDistanceToWorld(double pixels) {
        return pixels / canvas.zoom() / viewport().scale();
    }

    // ---------- textos exibidos na interface ----------

    public ReadOnlyStringProperty coordinatesTextProperty() {
        return coordinatesText.getReadOnlyProperty();
    }

    public ReadOnlyStringProperty hintTextProperty() {
        return hintText.getReadOnlyProperty();
    }

    public ReadOnlyStringProperty renderInfoTextProperty() {
        return renderInfoText.getReadOnlyProperty();
    }

    // ---------- mouse ----------

    private void registerMouseHandlers() {
        canvas.setOnMousePressed(event -> handle(event, (tool, point) ->
                tool.mousePressed(point, event.getButton() == MouseButton.PRIMARY)));
        canvas.setOnMouseMoved(event -> handle(event, Tool::mouseMoved));
        canvas.setOnMouseDragged(event -> handle(event, Tool::mouseDragged));
        canvas.setOnMouseReleased(event -> handle(event, Tool::mouseReleased));
    }

    /** Converte a posição do mouse para o mundo, repassa à ferramenta e atualiza a sobreposição. */
    private void handle(MouseEvent event, BiConsumer<Tool, Point> action) {
        if (activeTool == null) {
            return;
        }
        double dx = canvas.toDeviceX(event.getX());
        double dy = canvas.toDeviceY(event.getY());
        Point world = viewport().toWorld(dx, dy);
        coordinatesText.set(String.format("mundo (%.1f, %.1f)  |  pixel [coluna %d, linha %d]",
                world.x(), world.y(), (int) Math.floor(dx), (int) Math.floor(dy)));
        action.accept(activeTool, world);
        refreshOverlay();
    }
}

package cg.tp2.ui;

import cg.tp2.raster.RasterImage;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.PixelFormat;

/**
 * Exibe a imagem gerada, ampliando cada pixel para um bloco zoom × zoom
 * (vizinho mais próximo), para que o serrilhado e os tons intermediários do
 * antialiasing fiquem visíveis.
 *
 * Não desenha geometria: só copia a matriz de pixels para a tela. A camada
 * de sobreposição (pré-visualização e seleção) é exibida por cima, mas não
 * faz parte da imagem exportada.
 */
public class ImageCanvas extends Canvas {

    private static final int GRID_COLOR = 0xFFE0E0E0;

    private RasterImage image;
    private RasterImage overlay;
    private int zoom = 1;
    private boolean showGrid;

    public void show(RasterImage image, RasterImage overlay) {
        this.image = image;
        this.overlay = overlay;
        resize();
        render();
    }

    public void setOverlay(RasterImage overlay) {
        this.overlay = overlay;
        render();
    }

    public void setZoom(int zoom) {
        this.zoom = Math.max(1, zoom);
        resize();
        render();
    }

    public int zoom() {
        return zoom;
    }

    public void setShowGrid(boolean showGrid) {
        this.showGrid = showGrid;
        render();
    }

    private void resize() {
        if (image != null) {
            setWidth(image.width() * zoom);
            setHeight(image.height() * zoom);
        }
    }

    public void render() {
        if (image == null) {
            return;
        }
        int w = image.width() * zoom;
        int h = image.height() * zoom;
        int[] screen = new int[w * h];
        boolean grid = showGrid && zoom >= 6;
        for (int y = 0; y < image.height(); y++) {
            for (int x = 0; x < image.width(); x++) {
                int color = image.get(x, y);
                if (overlay != null && overlay.width() == image.width() && overlay.height() == image.height()) {
                    int o = overlay.get(x, y);
                    if ((o >>> 24) != 0) {
                        color = o;
                    }
                }
                for (int dy = 0; dy < zoom; dy++) {
                    int offset = (y * zoom + dy) * w + x * zoom;
                    for (int dx = 0; dx < zoom; dx++) {
                        boolean border = grid && (dx == zoom - 1 || dy == zoom - 1) && color == RasterImage.WHITE;
                        screen[offset + dx] = border ? GRID_COLOR : color;
                    }
                }
            }
        }
        getGraphicsContext2D().getPixelWriter().setPixels(0, 0, w, h,
                PixelFormat.getIntArgbInstance(), screen, 0, w);
    }

    /** Posição do mouse → coordenada contínua do dispositivo (pixels da imagem). */
    public double toDeviceX(double mouseX) {
        return mouseX / zoom;
    }

    public double toDeviceY(double mouseY) {
        return mouseY / zoom;
    }
}

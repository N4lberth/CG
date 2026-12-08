package cg.tp2.raster;

import cg.tp2.model.Point;
import cg.tp2.model.Scene;

/**
 * Transformação janela → viewport: converte coordenadas do MUNDO (cartesianas,
 * origem no centro, Y para cima, janela de {@link Scene#WORLD_WIDTH} ×
 * {@link Scene#WORLD_HEIGHT}) em coordenadas do DISPOSITIVO (pixels, origem no
 * canto superior esquerdo, Y para baixo), para uma imagem de largura × altura.
 *
 * <pre>
 *   xd = offsetX + (xw − xmin) · s
 *   yd = offsetY + (ymax − yw) · s      (inversão do eixo Y)
 * </pre>
 *
 * A escala {@code s} é a mesma nos dois eixos (a cena não é distorcida); se a
 * proporção da imagem for diferente de 4:3, a cena fica centralizada.
 *
 * As coordenadas do dispositivo são contínuas ({@code double}): o pixel (i, j)
 * é o quadrado [i, i+1] × [j, j+1]. Por isso a mesma cena pode ser rasterizada
 * em qualquer resolução, e a superamostragem com fator k usa simplesmente
 * uma viewport k vezes maior.
 */
public final class Viewport {

    private final int width;
    private final int height;
    private final double scale;
    private final double offsetX;
    private final double offsetY;

    public Viewport(int width, int height) {
        this.width = width;
        this.height = height;
        this.scale = Math.min(width / Scene.WORLD_WIDTH, height / Scene.WORLD_HEIGHT);
        this.offsetX = (width - Scene.WORLD_WIDTH * scale) / 2;
        this.offsetY = (height - Scene.WORLD_HEIGHT * scale) / 2;
    }

    public double toDeviceX(double worldX) {
        return offsetX + (worldX + Scene.WORLD_WIDTH / 2) * scale;
    }

    public double toDeviceY(double worldY) {
        return offsetY + (Scene.WORLD_HEIGHT / 2 - worldY) * scale;
    }

    public Point toDevice(Point world) {
        return new Point(toDeviceX(world.x()), toDeviceY(world.y()));
    }

    /** Conversão inversa (dispositivo → mundo), usada para os cliques do mouse. */
    public Point toWorld(double deviceX, double deviceY) {
        return new Point(
                (deviceX - offsetX) / scale - Scene.WORLD_WIDTH / 2,
                Scene.WORLD_HEIGHT / 2 - (deviceY - offsetY) / scale);
    }

    /** Converte um comprimento do mundo (ex.: raio) para pixels. */
    public double toDeviceLength(double worldLength) {
        return worldLength * scale;
    }

    /** Pixels por unidade do mundo. */
    public double scale() {
        return scale;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }
}

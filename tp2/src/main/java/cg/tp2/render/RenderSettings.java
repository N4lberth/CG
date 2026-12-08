package cg.tp2.render;

import cg.tp2.algorithms.antialiasing.DownsampleFilter;
import cg.tp2.model.LineAlgorithm;

/**
 * Parâmetros de uma renderização.
 *
 * @param width         largura da imagem final, em pixels
 * @param height        altura da imagem final, em pixels
 * @param mode          técnica de antialiasing
 * @param factor        superamostragem: amostras por eixo (k), k² amostras por pixel
 * @param filter        superamostragem: filtro de redução
 * @param strokeWidth   espessura do traçado, em pixels da imagem final
 * @param lineAlgorithm sem antialiasing: algoritmo das retas de 1 pixel
 */
public record RenderSettings(
        int width,
        int height,
        AntialiasingMode mode,
        int factor,
        DownsampleFilter filter,
        double strokeWidth,
        LineAlgorithm lineAlgorithm) {

    public static final int MAX_SIZE = 4000;
    public static final int MAX_FACTOR = 16;

    public RenderSettings {
        if (width < 1 || height < 1 || width > MAX_SIZE || height > MAX_SIZE) {
            throw new IllegalArgumentException("Resolução deve estar entre 1 e " + MAX_SIZE);
        }
        if (factor < 1 || factor > MAX_FACTOR) {
            throw new IllegalArgumentException("Fator de superamostragem deve estar entre 1 e " + MAX_FACTOR);
        }
        if (strokeWidth <= 0) {
            throw new IllegalArgumentException("Espessura deve ser positiva");
        }
    }

    public static RenderSettings defaults() {
        return new RenderSettings(200, 150, AntialiasingMode.NONE, 4, DownsampleFilter.BOX, 1.0,
                LineAlgorithm.BRESENHAM);
    }

    public RenderSettings withMode(AntialiasingMode value) {
        return new RenderSettings(width, height, value, factor, filter, strokeWidth, lineAlgorithm);
    }

    public RenderSettings withResolution(int w, int h) {
        return new RenderSettings(w, h, mode, factor, filter, strokeWidth, lineAlgorithm);
    }

    public RenderSettings withFactor(int value) {
        return new RenderSettings(width, height, mode, value, filter, strokeWidth, lineAlgorithm);
    }

    public RenderSettings withFilter(DownsampleFilter value) {
        return new RenderSettings(width, height, mode, factor, value, strokeWidth, lineAlgorithm);
    }

    public RenderSettings withStrokeWidth(double value) {
        return new RenderSettings(width, height, mode, factor, filter, value, lineAlgorithm);
    }

    public RenderSettings withLineAlgorithm(LineAlgorithm value) {
        return new RenderSettings(width, height, mode, factor, filter, strokeWidth, value);
    }

    /** Descrição curta, usada em legendas e nomes de arquivo. */
    public String describe() {
        return switch (mode) {
            case NONE -> "Sem AA";
            case SUPERSAMPLING -> "SSAA " + factor + "×" + factor + " (" + filter.name().toLowerCase() + ")";
            case AREA -> "Área";
        } + " — " + width + "×" + height;
    }
}

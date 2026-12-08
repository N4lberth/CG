package cg.tp2;

import cg.tp2.algorithms.antialiasing.DownsampleFilter;
import cg.tp2.io.PngWriter;
import cg.tp2.model.SampleScene;
import cg.tp2.model.Shape;
import cg.tp2.raster.RasterImage;
import cg.tp2.render.AntialiasingMode;
import cg.tp2.render.RenderResult;
import cg.tp2.render.RenderSettings;
import cg.tp2.render.SceneRenderer;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;

/**
 * Gera, sem interface gráfica, as imagens e a tabela de tempos usadas no
 * documento técnico (análise comparativa), a partir da cena de exemplo.
 *
 * <pre>
 *   java -Djava.awt.headless=true -cp target/classes cg.tp2.BatchExport [pasta-de-saída]
 * </pre>
 *
 * Arquivos gerados:
 * <ul>
 *   <li>{@code cena-<W>x<H>-<modo>.png}: a cena em cada resolução e técnica;</li>
 *   <li>{@code comparacao-<W>x<H>.png}: sem AA × SSAA 4×4 × área, lado a lado e ampliadas;</li>
 *   <li>{@code detalhe-*.png}: recortes ampliados para ver os pixels;</li>
 *   <li>{@code tempos.csv}: tempo mediano e amostras de cada configuração.</li>
 * </ul>
 * As legendas das montagens usam Java2D apenas para escrever texto.
 */
public final class BatchExport {

    private static final int[][] RESOLUTIONS = {{100, 75}, {200, 150}, {400, 300}, {800, 600}};
    private static final int WARMUP_RUNS = 3;
    private static final int TIMED_RUNS = 7;

    private final SceneRenderer renderer = new SceneRenderer();
    private final List<Shape> scene = SampleScene.create();
    private final File outputDir;

    private BatchExport(File outputDir) {
        this.outputDir = outputDir;
    }

    public static void main(String[] args) throws IOException {
        File dir = new File(args.length > 0 ? args[0] : "docs/imagens");
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("Não foi possível criar " + dir);
        }
        new BatchExport(dir).run();
    }

    /** Configurações comparadas em cada resolução. */
    private static List<RenderSettings> configurations(int width, int height) {
        RenderSettings base = RenderSettings.defaults().withResolution(width, height);
        List<RenderSettings> list = new ArrayList<>();
        list.add(base.withMode(AntialiasingMode.NONE));
        for (int k : new int[] {2, 4, 8}) {
            list.add(base.withMode(AntialiasingMode.SUPERSAMPLING).withFactor(k).withFilter(DownsampleFilter.BOX));
        }
        list.add(base.withMode(AntialiasingMode.SUPERSAMPLING).withFactor(4).withFilter(DownsampleFilter.TENT));
        list.add(base.withMode(AntialiasingMode.SUPERSAMPLING).withFactor(4).withFilter(DownsampleFilter.GAUSSIAN));
        list.add(base.withMode(AntialiasingMode.AREA));
        return list;
    }

    private void run() throws IOException {
        // Aquecimento global: o compilador JIT otimiza o código antes de qualquer medição
        for (int[] res : RESOLUTIONS) {
            for (RenderSettings settings : configurations(res[0], res[1])) {
                renderer.render(scene, settings);
            }
        }
        try (PrintWriter csv = new PrintWriter(new File(outputDir, "tempos.csv"), StandardCharsets.UTF_8)) {
            csv.println("largura,altura,modo,fator,filtro,amostras,tempo_mediano_ms,tempo_min_ms,erro_medio,erro_maximo");
            for (int[] res : RESOLUTIONS) {
                RasterImage reference = render(RenderSettings.defaults()
                        .withResolution(res[0], res[1]).withMode(AntialiasingMode.AREA));
                for (RenderSettings settings : configurations(res[0], res[1])) {
                    Timing timing = measure(settings);
                    PngWriter.write(timing.result.image(), new File(outputDir, fileName(settings)));
                    double[] error = errorAgainst(timing.result.image(), reference);
                    csv.printf(Locale.ROOT, "%d,%d,%s,%d,%s,%d,%.3f,%.3f,%.2f,%.0f%n",
                            settings.width(), settings.height(), settings.mode().name(),
                            settings.mode() == AntialiasingMode.SUPERSAMPLING ? settings.factor() : 1,
                            settings.mode() == AntialiasingMode.SUPERSAMPLING ? settings.filter().name() : "-",
                            timing.result.samples(), timing.medianMillis, timing.minMillis, error[0], error[1]);
                    System.out.printf(Locale.ROOT, "%-40s %10.2f ms   erro médio %6.2f%n",
                            settings.describe(), timing.medianMillis, error[0]);
                }
            }
        }
        writeComparisonSheets();
    }

    /**
     * Erro em relação à amostragem por área (cobertura exata): diferença
     * absoluta média e máxima, em níveis de cinza (0 a 255), considerando só
     * os pixels que não são fundo branco em pelo menos uma das imagens.
     * A cena de exemplo é em tons de cinza, então basta o canal azul.
     */
    private static double[] errorAgainst(RasterImage image, RasterImage reference) {
        double sum = 0;
        double max = 0;
        int count = 0;
        for (int i = 0; i < image.data().length; i++) {
            int a = image.data()[i] & 0xFF;
            int b = reference.data()[i] & 0xFF;
            if (a != 255 || b != 255) {
                double d = Math.abs(a - b);
                sum += d;
                max = Math.max(max, d);
                count++;
            }
        }
        return new double[] {count == 0 ? 0 : sum / count, max};
    }

    private record Timing(RenderResult result, double medianMillis, double minMillis) {
    }

    /** Executa várias vezes (após aquecer a JVM) e usa a mediana, menos sensível a ruído. */
    private Timing measure(RenderSettings settings) {
        RenderResult last = null;
        for (int i = 0; i < WARMUP_RUNS; i++) {
            last = renderer.render(scene, settings);
        }
        double[] times = new double[TIMED_RUNS];
        for (int i = 0; i < TIMED_RUNS; i++) {
            last = renderer.render(scene, settings);
            times[i] = last.millis();
        }
        Arrays.sort(times);
        return new Timing(last, times[TIMED_RUNS / 2], times[0]);
    }

    public static String fileName(RenderSettings s) {
        String mode = switch (s.mode()) {
            case NONE -> "sem-aa";
            case SUPERSAMPLING -> "ssaa" + s.factor() + "-" + s.filter().name().toLowerCase();
            case AREA -> "area";
        };
        return "cena-" + s.width() + "x" + s.height() + "-" + mode + ".png";
    }

    // ---------- montagens para o relatório ----------

    private void writeComparisonSheets() throws IOException {
        RenderSettings base = RenderSettings.defaults();
        RenderSettings none = base.withMode(AntialiasingMode.NONE);
        RenderSettings ssaa = base.withMode(AntialiasingMode.SUPERSAMPLING).withFactor(4);
        RenderSettings area = base.withMode(AntialiasingMode.AREA);
        List<String> mainLabels = List.of("Sem antialiasing", "Superamostragem 4×4 (caixa)", "Amostragem por área");

        // Cena inteira, lado a lado, em cada resolução (ampliada para a mesma largura de 600 px)
        for (int[] res : RESOLUTIONS) {
            int zoom = Math.max(1, 600 / res[0]);
            List<RasterImage> panels = new ArrayList<>();
            for (RenderSettings s : List.of(none, ssaa, area)) {
                panels.add(PngWriter.enlarge(render(s.withResolution(res[0], res[1])), zoom));
            }
            sheet(panels, mainLabels, "comparacao-" + res[0] + "x" + res[1] + ".png");
        }

        // Detalhes ampliados (resolução 200×150): leque, estrela e discos pequenos.
        // {x, y, largura, altura, zoom} em pixels da imagem 200×150.
        int[][] crops = {{4, 14, 78, 78, 6}, {119, 15, 68, 62, 7}, {82, 58, 40, 18, 12}};
        String[] cropNames = {"leque", "estrela", "discos"};
        for (int c = 0; c < crops.length; c++) {
            List<RasterImage> panels = new ArrayList<>();
            for (RenderSettings s : List.of(none, ssaa, area)) {
                panels.add(detail(render(s), crops[c]));
            }
            sheet(panels, mainLabels, "detalhe-" + cropNames[c] + ".png");
        }

        // Efeito do fator k (caixa) no leque
        List<RasterImage> factors = new ArrayList<>();
        List<String> factorLabels = new ArrayList<>();
        for (int k : new int[] {2, 4, 8, 16}) {
            factors.add(detail(render(ssaa.withFactor(k)), crops[0]));
            factorLabels.add("SSAA " + k + "×" + k + " (" + k * k + " amostras/pixel)");
        }
        sheet(factors, factorLabels, "detalhe-fatores.png");

        // Efeito do filtro de redução (k = 4) no leque
        List<RasterImage> filters = new ArrayList<>();
        List<String> filterLabels = new ArrayList<>();
        for (DownsampleFilter f : DownsampleFilter.values()) {
            filters.add(detail(render(ssaa.withFilter(f)), crops[0]));
            filterLabels.add("SSAA 4×4 — " + f);
        }
        sheet(filters, filterLabels, "detalhe-filtros.png");
    }

    private RasterImage render(RenderSettings settings) {
        return renderer.render(scene, settings).image();
    }

    private static RasterImage detail(RasterImage image, int[] crop) {
        return PngWriter.enlarge(PngWriter.crop(image, crop[0], crop[1], crop[2], crop[3]), crop[4]);
    }

    /** Coloca os painéis lado a lado, com legenda acima de cada um. */
    private void sheet(List<RasterImage> panels, List<String> labels, String name) throws IOException {
        int gap = 16;
        int labelHeight = 28;
        int panelWidth = panels.get(0).width();
        int panelHeight = panels.get(0).height();
        int width = panels.size() * panelWidth + (panels.size() + 1) * gap;
        int height = panelHeight + labelHeight + 2 * gap;

        BufferedImage sheet = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0xECEFF1));
        g.fillRect(0, 0, width, height);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        for (int i = 0; i < panels.size(); i++) {
            int x = gap + i * (panelWidth + gap);
            g.setColor(new Color(0x263238));
            g.drawString(labels.get(i), x, gap + 18);
            g.drawImage(PngWriter.toBufferedImage(panels.get(i)), x, gap + labelHeight, null);
            g.setColor(new Color(0x90A4AE));
            g.drawRect(x - 1, gap + labelHeight - 1, panelWidth + 1, panelHeight + 1);
        }
        g.dispose();
        ImageIO.write(sheet, "png", new File(outputDir, name));
    }
}

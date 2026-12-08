package cg.tp2.raster;

import static org.junit.jupiter.api.Assertions.assertEquals;

import cg.tp2.model.Point;
import org.junit.jupiter.api.Test;

class ViewportTest {

    @Test
    void worldWindowMapsToTheWholeImage() {
        Viewport v = new Viewport(200, 150);
        assertEquals(new Point(0, 0), v.toDevice(new Point(-200, 150)));    // canto superior esquerdo
        assertEquals(new Point(200, 150), v.toDevice(new Point(200, -150))); // canto inferior direito
        assertEquals(new Point(100, 75), v.toDevice(new Point(0, 0)));       // origem no centro
    }

    @Test
    void yAxisIsInverted() {
        Viewport v = new Viewport(400, 300);
        assertEquals(v.toDeviceY(0) - 10, v.toDeviceY(10), 1e-12);
    }

    @Test
    void differentAspectRatioKeepsSceneUndistortedAndCentered() {
        Viewport v = new Viewport(600, 150); // 4:1
        assertEquals(0.5, v.scale(), 1e-12);
        assertEquals(300, v.toDeviceX(0), 1e-12);
        assertEquals(200, v.toDeviceX(-200), 1e-12);
    }

    @Test
    void toWorldIsTheInverse() {
        Viewport v = new Viewport(321, 123);
        Point p = new Point(37.25, -81.5);
        Point d = v.toDevice(p);
        Point back = v.toWorld(d.x(), d.y());
        assertEquals(p.x(), back.x(), 1e-9);
        assertEquals(p.y(), back.y(), 1e-9);
    }

    @Test
    void supersampledViewportIsScaledByTheFactor() {
        Viewport low = new Viewport(200, 150);
        Viewport high = new Viewport(800, 600);
        Point p = new Point(12.3, 45.6);
        assertEquals(low.toDeviceX(p.x()) * 4, high.toDeviceX(p.x()), 1e-9);
        assertEquals(low.toDeviceY(p.y()) * 4, high.toDeviceY(p.y()), 1e-9);
    }
}

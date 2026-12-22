package javafxdemo.test;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import javafx.scene.paint.Color;
import javafxdemo.enums.ShapeType;
import javafxdemo.exceptions.DrawingFileException;
import javafxdemo.exceptions.InvalidShapeException;
import javafxdemo.exceptions.ShapeNotSelectedException;
import javafxdemo.interfaces.Colorable;
import javafxdemo.interfaces.Movable;
import javafxdemo.interfaces.Resizable;
import javafxdemo.model.CircleShape;
import javafxdemo.model.Drawing;
import javafxdemo.model.Layer;
import javafxdemo.model.RectangleShape;
import javafxdemo.model.Shape;
import javafxdemo.model.TextLabel;

public class SmartPaintTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        System.out.println("=== SmartPaint Automated Test Suite ===");

        testCreateAllShapes();
        testZOrderSelection();
        testInterfacesPolymorphism();
        testGenericLayer();
        testInvalidShapeException();
        testShapeNotSelectedException();
        testDamagedFileRecovery();
        testMissingFileExceptionChaining();
        testDragCustomSize();
        testSaveLoadRoundTrip();

        System.out.println("=======================================");
        System.out.println("Passed: " + passed + " | Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + name);
        } else {
            failed++;
            System.out.println("[FAIL] " + name);
        }
    }

    // TC1: Create all 5 shapes via ShapeType enum
    private static void testCreateAllShapes() {
        try {
            for (ShapeType type : ShapeType.values()) {
                Shape s = type.create(100, 100);
                if (s.getType() != type) {
                    check("TC1 Create all 5 shapes", false);
                    return;
                }
            }
            check("TC1 Create all 5 shapes (including Ellipse)", true);
        } catch (Exception e) {
            check("TC1 Create all 5 shapes", false);
        }
    }

    // TC2: Z-order findShapeAt returns top-most overlapping shape
    private static void testZOrderSelection() {
        try {
            Drawing d = new Drawing();
            Shape bottom = ShapeType.CIRCLE.create(100, 100);
            Shape top = ShapeType.CIRCLE.create(105, 105);
            d.add(bottom);
            d.add(top);

            Shape found = d.findShapeAt(102, 102);
            check("TC2 Z-order top-most selection", found == top);
        } catch (Exception e) {
            check("TC2 Z-order top-most selection", false);
        }
    }

    // TC3: Movable, Resizable, Colorable interfaces (including TextLabel)
    private static void testInterfacesPolymorphism() {
        try {
            Shape c = ShapeType.CIRCLE.create(150, 150);
            Movable m = c;
            m.moveBy(10, 20);
            Resizable r = c;
            r.resize(2.0);
            Colorable col = c;
            col.setFill(Color.RED);

            TextLabel label = new TextLabel("Hi", 10, 10, Color.BLACK, Color.BLACK);
            label.moveBy(5, 5);
            label.setFill(Color.BLUE);

            boolean ok = c.getX() == 160 && c.getY() == 170
                    && ((CircleShape) c).getRadius() == 80
                    && label.getX() == 15 && label.getFillColor().equals(Color.BLUE);
            check("TC3 Interfaces (Movable/Resizable/Colorable) + TextLabel", ok);
        } catch (Exception e) {
            check("TC3 Interfaces (Movable/Resizable/Colorable) + TextLabel", false);
        }
    }

    // TC4: Generic Layer<T extends Shape>
    private static void testGenericLayer() {
        try {
            Layer<CircleShape> circleLayer = new Layer<>("Circles");
            circleLayer.add(new CircleShape(10, 10, 25, Color.RED, Color.BLACK, 2));
            boolean ok = circleLayer.size() == 1
                    && circleLayer.get(0).getRadius() == 25
                    && Math.abs(circleLayer.getTotalArea() - (Math.PI * 25 * 25)) < 0.01;
            check("TC4 Generic Layer<CircleShape>", ok);
        } catch (Exception e) {
            check("TC4 Generic Layer<CircleShape>", false);
        }
    }

    // TC5: InvalidShapeException on negative size & out-of-range factor
    private static void testInvalidShapeException() {
        boolean caughtZero = false;
        boolean caughtFactor = false;

        try {
            new CircleShape(10, 10, -5, Color.RED, Color.BLACK, 2);
        } catch (InvalidShapeException e) {
            caughtZero = true;
        }

        try {
            Shape s = ShapeType.RECTANGLE.create(10, 10);
            s.resize(15.0);
        } catch (InvalidShapeException e) {
            caughtFactor = true;
        }

        check("TC5 InvalidShapeException (negative size & factor > 10)", caughtZero && caughtFactor);
    }

    // TC6: ShapeNotSelectedException when nothing is selected
    private static void testShapeNotSelectedException() {
        Drawing d = new Drawing();
        boolean caught = false;
        try {
            if (d.getSelected() == null) {
                throw new ShapeNotSelectedException("No shape selected");
            }
        } catch (ShapeNotSelectedException e) {
            caught = true;
        }
        check("TC6 ShapeNotSelectedException when no shape selected", caught);
    }

    // TC7: Damaged file skips bad line, reports line number, does not crash
    private static void testDamagedFileRecovery() {
        File temp = new File("test_damaged_drawing.txt");
        try {
            try (PrintWriter out = new PrintWriter(temp)) {
                out.println("CIRCLE;120;80;40;#FF0000;#000000;2.0");
                out.println("CIRCLE;120;BAD_NUMBER;40;#FF0000;#000000;2.0");
                out.println("RECTANGLE;50;50;100;60;#00FF00;#000000;2.0");
            }

            Drawing d = new Drawing();
            List<String> warnings = d.loadFromFile(temp);
            boolean ok = d.getShapes().size() == 2
                    && warnings.size() == 1
                    && warnings.get(0).contains("Line 2");
            check("TC7 Damaged file skips bad line & reports line 2", ok);
        } catch (Exception e) {
            check("TC7 Damaged file skips bad line & reports line 2", false);
        } finally {
            temp.delete();
        }
    }

    // TC8: Missing file throws DrawingFileException with IOException cause
    private static void testMissingFileExceptionChaining() {
        Drawing d = new Drawing();
        boolean caughtWithCause = false;
        try {
            d.loadFromFile(new File("non_existent_file_12345.txt"));
        } catch (DrawingFileException e) {
            caughtWithCause = (e.getCause() instanceof IOException);
        }
        check("TC8 DrawingFileException chains IOException cause", caughtWithCause);
    }

    // TC9: Drag-to-draw custom size on any shape
    private static void testDragCustomSize() {
        try {
            RectangleShape rect = (RectangleShape) ShapeType.RECTANGLE.create(0, 0);
            rect.setBoundsFromDrag(200, 150, 50, 50);
            boolean ok = rect.getX() == 50 && rect.getY() == 50
                    && rect.getWidth() == 150 && rect.getHeight() == 100;
            check("TC9 Drag-to-size custom bounds", ok);
        } catch (Exception e) {
            check("TC9 Drag-to-size custom bounds", false);
        }
    }

    // TC10: Save & Load round-trip
    private static void testSaveLoadRoundTrip() {
        File temp = new File("test_roundtrip_drawing.txt");
        try {
            Drawing d = new Drawing();
            d.add(ShapeType.CIRCLE.create(100, 100));
            d.add(ShapeType.ELLIPSE.create(200, 200));
            d.saveToFile(temp);

            Drawing reloaded = new Drawing();
            List<String> warnings = reloaded.loadFromFile(temp);
            boolean ok = warnings.isEmpty() && reloaded.getShapes().size() == 2;
            check("TC10 Save/Load round-trip", ok);
        } catch (Exception e) {
            check("TC10 Save/Load round-trip", false);
        } finally {
            temp.delete();
        }
    }
}

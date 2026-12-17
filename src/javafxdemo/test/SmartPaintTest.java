package javafxdemo.test;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import javafx.scene.paint.Color;
import javafxdemo.enums.ResizeCorner;
import javafxdemo.enums.ShapeType;
import javafxdemo.exceptions.DrawingFileException;
import javafxdemo.exceptions.InvalidShapeException;
import javafxdemo.exceptions.ShapeNotSelectedException;
import javafxdemo.interfaces.Colorable;
import javafxdemo.interfaces.Movable;
import javafxdemo.interfaces.Resizable;
import javafxdemo.model.CircleShape;
import javafxdemo.model.Drawing;
import javafxdemo.model.EllipseShape;
import javafxdemo.model.Layer;
import javafxdemo.model.LineShape;
import javafxdemo.model.RectangleShape;
import javafxdemo.model.Shape;
import javafxdemo.model.TextLabel;
import javafxdemo.model.TriangleShape;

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
        testTinyShapeSelectable();
        testDragExactSmallSize();
        testResizeFactorAndFloor();
        testInvalidFactorsRejected();
        testCanvasBounds();
        testCornerResizeKeepsOppositeFixed();
        testCornerResizeOtherShapes();
        testFactorResizeAroundCenter();
        testDrawStaysInsideCanvas();
        testThinLineSelectionAndEndpointGrab();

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

    // Test 1: Normal - create all 5 shapes via ShapeType enum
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

    // Test 2: Normal - z-order findShapeAt returns top-most overlapping shape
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

    // Test 3: Normal - Movable, Resizable, Colorable interfaces (including TextLabel)
    private static void testInterfacesPolymorphism() {
        try {
            Shape c = ShapeType.CIRCLE.create(50, 50);
            Movable m = c;
            m.moveBy(10, 20);
            Resizable r = c;
            r.resize(2.0);
            Colorable col = c;
            col.setFill(Color.RED);

            TextLabel label = new TextLabel("Hi", 10, 10, Color.BLACK, Color.BLACK);
            label.moveBy(5, 5);
            label.setFill(Color.BLUE);

            // After resize(2) the radius-80 circle would cross the top/left
            // canvas edges, so it is clamped back inside: center (80, 80)
            boolean ok = c.getX() == 80 && c.getY() == 80
                    && ((CircleShape) c).getRadius() == 80
                    && label.getX() == 15 && label.getFillColor().equals(Color.BLUE);
            check("TC3 Interfaces (Movable/Resizable/Colorable) + TextLabel", ok);
        } catch (Exception e) {
            check("TC3 Interfaces (Movable/Resizable/Colorable) + TextLabel", false);
        }
    }

    // Test 4: Normal - Generic Layer<T extends Shape>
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

    // Test 5: Error - InvalidShapeException on zero/negative size and out-of-range factor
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

    // Test 6: Error - ShapeNotSelectedException when nothing is selected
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

    // Test 7: Error - Damaged file skips bad line, reports line number, does not crash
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

    // Test 8: Error - Missing file throws DrawingFileException with IOException cause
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

    // Test 9: Normal - Drag-to-draw custom size on any shape
    private static void testDragCustomSize() {
        try {
            RectangleShape rect = (RectangleShape) ShapeType.RECTANGLE.create(0, 0);
            rect.setBoundsFromDrag(200, 150, 50, 50); // reverse drag up-left
            boolean ok = rect.getX() == 50 && rect.getY() == 50
                    && rect.getWidth() == 150 && rect.getHeight() == 100;
            check("TC9 Drag-to-size custom bounds (reverse direction)", ok);
        } catch (Exception e) {
            check("TC9 Drag-to-size custom bounds (reverse direction)", false);
        }
    }

    // Test 10: Normal - Save/Load round-trip preserves shapes and order
    private static void testSaveLoadRoundTrip() {
        File temp = new File("test_roundtrip_drawing.txt");
        try {
            Drawing d = new Drawing();
            d.add(ShapeType.CIRCLE.create(100, 100));
            d.add(ShapeType.RECTANGLE.create(100, 100));
            d.saveToFile(temp);

            Drawing reloaded = new Drawing();
            List<String> warnings = reloaded.loadFromFile(temp);
            boolean ok = warnings.isEmpty() && reloaded.getShapes().size() == 2
                    && reloaded.getShapes().get(0).getType() == ShapeType.CIRCLE
                    && reloaded.getShapes().get(1).getType() == ShapeType.RECTANGLE;
            check("TC10 Save/Load round-trip preserves order", ok);
        } catch (Exception e) {
            check("TC10 Save/Load round-trip preserves order", false);
        } finally {
            temp.delete();
        }
    }

    // Test 11: Normal - a small shape can be found (contains is exact: inside
    // hits, outside misses), then moved, resized and recolored
    private static void testTinyShapeSelectable() {
        try {
            Drawing d = new Drawing();
            RectangleShape rect = new RectangleShape(100, 100, 20, 20, Color.RED, Color.BLACK, 2);
            CircleShape circle = new CircleShape(200, 200, 10, Color.RED, Color.BLACK, 2);
            d.add(rect);
            d.add(circle);

            boolean insideRectHit = d.findShapeAt(110, 110) == rect;
            boolean outsideRectMiss = d.findShapeAt(95, 95) == null;
            boolean circleCenterHit = d.findShapeAt(200, 200) == circle;
            boolean circleOutsideMiss = d.findShapeAt(200, 182) == null;

            d.selectShape(rect);
            rect.moveBy(5, 5);
            rect.resize(2.0);
            rect.setFill(Color.BLUE);
            boolean stillUsable = d.getSelected() == rect
                    && rect.getX() == 95 && rect.getY() == 95
                    && rect.getWidth() == 40 && rect.getHeight() == 40
                    && rect.getFillColor().equals(Color.BLUE);

            check("TC11 Tiny shape selectable/movable/resizable/recolorable",
                    insideRectHit && outsideRectMiss && circleCenterHit && circleOutsideMiss && stillUsable);
        } catch (Exception e) {
            check("TC11 Tiny shape selectable/movable/resizable/recolorable", false);
        }
    }

    // Test 12: Normal - dragging a small size creates exactly that size
    // (only zero size is rejected)
    private static void testDragExactSmallSize() {
        try {
            RectangleShape rect = (RectangleShape) ShapeType.RECTANGLE.create(0, 0);
            rect.setBoundsFromDrag(100, 100, 104, 103);
            boolean rectOk = rect.getWidth() == 4 && rect.getHeight() == 3
                    && rect.getX() == 100 && rect.getY() == 100;

            CircleShape circle = (CircleShape) ShapeType.CIRCLE.create(0, 0);
            circle.setBoundsFromDrag(100, 100, 103, 100);
            boolean circleOk = circle.getRadius() == 3;

            LineShape line = (LineShape) ShapeType.LINE.create(0, 0);
            line.setBoundsFromDrag(0, 0, 3, 4);
            boolean lineOk = (line.getMaxX() - line.getMinX()) == 3
                    && (line.getMaxY() - line.getMinY()) == 4;

            check("TC12 Small drag creates exact size", rectOk && circleOk && lineOk);
        } catch (Exception e) {
            check("TC12 Small drag creates exact size", false);
        }
    }

    // Test 13: Normal/Error - factor 0.1 is inside the valid range so it must
    // be allowed; only a result below 2px radius is rejected, then grow back
    private static void testResizeFactorAndFloor() {
        try {
            CircleShape circle = new CircleShape(100, 100, 20, Color.RED, Color.BLACK, 2);
            circle.resize(0.1); // radius 20 -> 2: allowed (factor is in 0.1-10)
            boolean shrinkOk = Math.abs(circle.getRadius() - 2.0) < 0.001;

            boolean caughtTooSmall = false;
            try {
                circle.resize(0.1); // would give radius 0.2px: must be rejected
            } catch (InvalidShapeException e) {
                caughtTooSmall = true;
            }
            boolean unchanged = Math.abs(circle.getRadius() - 2.0) < 0.001;

            circle.resize(2.0); // growing back must still work
            boolean grewBack = Math.abs(circle.getRadius() - 4.0) < 0.001;

            check("TC13 Factor 0.1 allowed, 2px floor, grow back works", shrinkOk && caughtTooSmall && unchanged && grewBack);
        } catch (Exception e) {
            check("TC13 Factor 0.1 allowed, 2px floor, grow back works", false);
        }
    }

    // Test 14: Error - NaN / Infinity / zero / negative factors and a NaN
    // constructor size are all rejected and leave the shape unchanged
    private static void testInvalidFactorsRejected() {
        try {
            CircleShape circle = new CircleShape(100, 100, 40, Color.RED, Color.BLACK, 2);
            boolean nanCaught = false;
            try {
                circle.resize(Double.NaN);
            } catch (InvalidShapeException e) {
                nanCaught = true;
            }
            boolean infCaught = false;
            try {
                circle.resize(Double.POSITIVE_INFINITY);
            } catch (InvalidShapeException e) {
                infCaught = true;
            }
            boolean zeroCaught = false;
            try {
                circle.resize(0);
            } catch (InvalidShapeException e) {
                zeroCaught = true;
            }
            boolean negativeCaught = false;
            try {
                circle.resize(-1.0);
            } catch (InvalidShapeException e) {
                negativeCaught = true;
            }
            boolean unchanged = circle.getRadius() == 40 && Double.isFinite(circle.getRadius());

            boolean nanCtorCaught = false;
            try {
                new CircleShape(0, 0, Double.NaN, Color.RED, Color.BLACK, 2);
            } catch (InvalidShapeException e) {
                nanCtorCaught = true;
            }

            check("TC14 Invalid factors (NaN/Inf/0/negative) rejected",
                    nanCaught && infCaught && zeroCaught && negativeCaught && unchanged && nanCtorCaught);
        } catch (Exception e) {
            check("TC14 Invalid factors (NaN/Inf/0/negative) rejected", false);
        }
    }

    // Test 15: Shapes never leave the 1240x620 canvas area - moving past an
    // edge shifts the shape back inside, oversize resizes are rejected,
    // resizes near an edge shift back inside, and drag coords are clamped
    private static void testCanvasBounds() {
        try {
            RectangleShape edgeRect = new RectangleShape(1200, 580, 90, 60, Color.RED, Color.BLACK, 2);
            edgeRect.moveBy(0, 0);
            boolean moveClampOk = edgeRect.getMaxX() == 1240 && edgeRect.getMaxY() == 620
                    && edgeRect.getX() == 1150 && edgeRect.getY() == 560;

            CircleShape edgeCircle = new CircleShape(1230, 610, 30, Color.RED, Color.BLACK, 2);
            edgeCircle.moveBy(50, 50);
            boolean circleMoveOk = edgeCircle.getX() == 1210 && edgeCircle.getY() == 590
                    && edgeCircle.getMaxX() == 1240 && edgeCircle.getMaxY() == 620;

            RectangleShape bigRect = new RectangleShape(0, 0, 800, 100, Color.RED, Color.BLACK, 2);
            boolean bigCaught = false;
            try {
                bigRect.resize(2.0); // width would become 1600 > canvas width
            } catch (InvalidShapeException e) {
                bigCaught = true;
            }
            boolean bigUnchanged = bigRect.getWidth() == 800;

            CircleShape bigCircle = new CircleShape(100, 100, 200, Color.RED, Color.BLACK, 2);
            boolean circleBigCaught = false;
            try {
                bigCircle.resize(2.0); // diameter would become 800 > canvas height
            } catch (InvalidShapeException e) {
                circleBigCaught = true;
            }
            boolean circleUnchanged = bigCircle.getRadius() == 200;

            RectangleShape nearEdge = new RectangleShape(1100, 500, 100, 80, Color.RED, Color.BLACK, 2);
            nearEdge.resize(2.0); // 200x160 would reach (1300, 660): shifted back inside
            boolean resizeClampOk = nearEdge.getWidth() == 200 && nearEdge.getHeight() == 160
                    && nearEdge.getX() == 1040 && nearEdge.getY() == 460
                    && nearEdge.getMaxX() == 1240 && nearEdge.getMaxY() == 620;

            RectangleShape dragged = (RectangleShape) ShapeType.RECTANGLE.create(0, 0);
            dragged.setBoundsFromDrag(-100, -50, 2000, 1000);
            boolean dragClampOk = dragged.getX() == 0 && dragged.getY() == 0
                    && dragged.getWidth() == 1240 && dragged.getHeight() == 620;

            LineShape longLine = new LineShape(0, 0, 700, 10, Color.RED, Color.BLACK, 2);
            boolean lineCaught = false;
            try {
                longLine.resize(2.0); // width would become 1400 > canvas width
            } catch (InvalidShapeException e) {
                lineCaught = true;
            }
            boolean lineUnchanged = longLine.getMaxX() == 700;

            check("TC15 Shapes clamped inside canvas (move/resize/drag)",
                    moveClampOk && circleMoveOk && bigCaught && bigUnchanged
                            && circleBigCaught && circleUnchanged && resizeClampOk
                            && dragClampOk && lineCaught && lineUnchanged);
        } catch (Exception e) {
            check("TC15 Shapes clamped inside canvas (move/resize/drag)", false);
        }
    }

    // Test 16: Dragging a corner handle moves ONLY that corner; the opposite
    // corner stays fixed (Rectangle and Circle), clamped inside the canvas
    private static void testCornerResizeKeepsOppositeFixed() {
        try {
            RectangleShape rect = new RectangleShape(100, 100, 80, 60, Color.RED, Color.BLACK, 2);
            rect.resizeFromCorner(ResizeCorner.TOP_RIGHT, 220, 70);
            // Bottom-left corner (100, 160) must not move; top-right follows mouse
            boolean rectOk = rect.getX() == 100 && rect.getY() == 70
                    && rect.getWidth() == 120 && rect.getHeight() == 90
                    && rect.getMaxY() == 160;

            rect.resizeFromCorner(ResizeCorner.BOTTOM_LEFT, 60, 200);
            // Now top-right (220, 70) is the fixed opposite corner
            boolean rectOk2 = rect.getX() == 60 && rect.getY() == 70
                    && rect.getWidth() == 160 && rect.getHeight() == 130
                    && rect.getMaxX() == 220;

            CircleShape circle = new CircleShape(200, 200, 40, Color.RED, Color.BLACK, 2);
            circle.resizeFromCorner(ResizeCorner.TOP_RIGHT, 280, 120);
            // Bottom-left edge point (160, 240) fixed; radius grows to 60
            boolean circleOk = circle.getRadius() == 60
                    && circle.getMinX() == 160 && circle.getMaxY() == 240;

            circle.resizeFromCorner(ResizeCorner.BOTTOM_LEFT, 100, 300);
            // Top-right edge point (280, 120) fixed; radius grows to 90
            boolean circleOk2 = circle.getRadius() == 90
                    && circle.getMaxX() == 280 && circle.getMinY() == 120;

            RectangleShape edgeRect = new RectangleShape(100, 100, 80, 60, Color.RED, Color.BLACK, 2);
            edgeRect.resizeFromCorner(ResizeCorner.TOP_RIGHT, 99999, -99999);
            // Dragged corner clamped to canvas corner (1240, 0); opposite stays (100, 160)
            boolean canvasClampOk = edgeRect.getX() == 100 && edgeRect.getY() == 0
                    && edgeRect.getWidth() == 1140 && edgeRect.getHeight() == 160
                    && edgeRect.getMaxX() == 1240 && edgeRect.getMaxY() == 160;

            check("TC16 Corner resize keeps opposite corner fixed (Rect/Circle)",
                    rectOk && rectOk2 && circleOk && circleOk2 && canvasClampOk);
        } catch (Exception e) {
            check("TC16 Corner resize keeps opposite corner fixed (Rect/Circle)", false);
        }
    }

    // Test 17: Same anchored behavior for Ellipse, Triangle and Line
    private static void testCornerResizeOtherShapes() {
        try {
            EllipseShape ellipse = new EllipseShape(200, 200, 50, 30, Color.RED, Color.BLACK, 2);
            ellipse.resizeFromCorner(ResizeCorner.BOTTOM_RIGHT, 300, 260);
            // Top-left corner (150, 170) fixed
            boolean ellipseOk = ellipse.getMinX() == 150 && ellipse.getMinY() == 170
                    && ellipse.getCenterX() == 225 && ellipse.getCenterY() == 215;

            TriangleShape triangle = new TriangleShape(200, 200, 80, 60, Color.RED, Color.BLACK, 2);
            triangle.resizeFromCorner(ResizeCorner.TOP_LEFT, 120, 140);
            // Bottom-right corner (240, 230) fixed
            boolean triangleOk = triangle.getMaxX() == 240 && triangle.getMaxY() == 230
                    && (triangle.getMaxX() - triangle.getMinX()) == 120
                    && (triangle.getMaxY() - triangle.getMinY()) == 90;

            LineShape line = new LineShape(100, 200, 100, -60, Color.RED, Color.BLACK, 2); // end (200,140)
            line.resizeFromCorner(ResizeCorner.TOP_RIGHT, 240, 100);
            // Start point (100, 200) fixed; end point follows the mouse
            boolean lineOk = line.getMinX() == 100 && line.getMaxY() == 200
                    && line.getMaxX() == 240 && line.getMinY() == 100;

            check("TC17 Corner resize keeps opposite fixed (Ellipse/Triangle/Line)",
                    ellipseOk && triangleOk && lineOk);
        } catch (Exception e) {
            check("TC17 Corner resize keeps opposite fixed (Ellipse/Triangle/Line)", false);
        }
    }

    // Test 18: Factor resize (toolbar Resize button) grows/shrinks around
    // the shape CENTER for every shape type, like drag-resizing does
    private static void testFactorResizeAroundCenter() {
        try {
            RectangleShape rect = new RectangleShape(100, 100, 100, 80, Color.RED, Color.BLACK, 2);
            rect.resize(2.0); // center (150,140) must stay, top-left moves to (50,60)
            boolean rectOk = rect.getWidth() == 200 && rect.getHeight() == 160
                    && rect.getX() == 50 && rect.getY() == 60
                    && rect.getCenterX() == 150 && rect.getCenterY() == 140;

            LineShape line = new LineShape(100, 100, 100, 50, Color.RED, Color.BLACK, 2);
            line.resize(2.0); // midpoint (150,125) must stay, endpoints (50,75)-(250,175)
            boolean lineOk = line.getMinX() == 50 && line.getMinY() == 75
                    && line.getMaxX() == 250 && line.getMaxY() == 175
                    && line.getCenterX() == 150 && line.getCenterY() == 125;

            CircleShape circle = new CircleShape(200, 200, 40, Color.RED, Color.BLACK, 2);
            circle.resize(0.5); // center stays (200,200), radius halves to 20
            boolean circleOk = circle.getX() == 200 && circle.getY() == 200 && circle.getRadius() == 20;

            check("TC18 Factor resize anchored at shape center", rectOk && lineOk && circleOk);
        } catch (Exception e) {
            check("TC18 Factor resize anchored at shape center", false);
        }
    }

    // Test 19: Drawing with a drag that ends far outside the canvas must
    // still produce shapes fully inside the 1240x620 drawing area
    private static void testDrawStaysInsideCanvas() {
        try {
            CircleShape circle = (CircleShape) ShapeType.CIRCLE.create(0, 0);
            circle.setBoundsFromDrag(100, 100, 2000, 1000);
            boolean circleOk = circle.getRadius() == 310
                    && circle.getMinX() == 0 && circle.getMinY() == 0
                    && circle.getMaxX() == 620 && circle.getMaxY() == 620;

            RectangleShape rect = (RectangleShape) ShapeType.RECTANGLE.create(0, 0);
            rect.setBoundsFromDrag(-500, -500, 3000, 2000);
            boolean rectOk = rect.getX() == 0 && rect.getY() == 0
                    && rect.getWidth() == 1240 && rect.getHeight() == 620;

            LineShape line = (LineShape) ShapeType.LINE.create(0, 0);
            line.setBoundsFromDrag(-100, -100, 2000, 1000);
            boolean lineOk = line.getMinX() == 0 && line.getMinY() == 0
                    && line.getMaxX() == 1240 && line.getMaxY() == 620;

            check("TC19 Drag-draw outside canvas stays inside (circle capped at 310px radius)",
                    circleOk && rectOk && lineOk);
        } catch (Exception e) {
            check("TC19 Drag-draw outside canvas stays inside (circle capped at 310px radius)", false);
        }
    }

    // Test 20: A thin vertical line can be selected (15px tolerance) and
    // grabbed by either endpoint (within 12px), and pulled by that end
    private static void testThinLineSelectionAndEndpointGrab() {
        try {
            LineShape line = new LineShape(500, 50, 0, 520, Color.RED, Color.BLACK, 2);
            boolean nearHit = line.contains(512, 300);       // 12px from the line
            boolean farMiss = !line.contains(520, 300);      // 20px from the line

            line.setSelected(true);
            boolean endpointGrab = line.getHandleAt(510, 54) == ResizeCorner.TOP_LEFT;
            boolean middleIsNotHandle = line.getHandleAt(500, 300) == null;

            line.resizeFromCorner(ResizeCorner.TOP_LEFT, 500, 20);
            boolean pulledOk = line.getMinY() == 20 && line.getMaxY() == 570;

            check("TC20 Thin line selectable + endpoint grab/resize", nearHit && farMiss && endpointGrab && middleIsNotHandle && pulledOk);
        } catch (Exception e) {
            check("TC20 Thin line selectable + endpoint grab/resize", false);
        }
    }
}

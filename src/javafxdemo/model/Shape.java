package javafxdemo.model;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafxdemo.enums.ResizeCorner;
import javafxdemo.enums.ShapeType;
import javafxdemo.exceptions.InvalidShapeException;
import javafxdemo.interfaces.Colorable;
import javafxdemo.interfaces.Movable;
import javafxdemo.interfaces.Resizable;
import javafxdemo.interfaces.Selectable;

public abstract class Shape implements Movable, Resizable, Colorable, Selectable {

    private static int nextId = 1;

    // A line has no area, so "contains" for it means within this many
    // pixels of the segment (otherwise a 2px line could never be clicked
    // by a student). This only affects lines, not filled shapes.
    protected static final double HIT_TOLERANCE = 15.0;

    // Size of the drawing canvas in the application. Shapes are always
    // kept inside this area when they are drawn, moved or resized.
    public static final double CANVAS_WIDTH = 1240.0;
    public static final double CANVAS_HEIGHT = 620.0;

    // Drawn corner-handle size, and the minimum size used while dragging
    // a corner handle so it cannot be pulled past the opposite corner.
    protected static final double HANDLE_SIZE = 8.0;
    protected static final double MIN_SIZE = 20.0;

    protected int id;
    protected double x;
    protected double y;
    protected Color fillColor;
    protected Color strokeColor;
    protected double strokeWidth;
    protected boolean selected;

    public Shape(double x, double y, Color fillColor, Color strokeColor, double strokeWidth) {
        this.id = nextId++;
        this.x = x;
        this.y = y;
        this.fillColor = fillColor;
        this.strokeColor = strokeColor;
        this.strokeWidth = strokeWidth;
        this.selected = false;
    }

    @Override
    public void moveBy(double dx, double dy) {
        this.x += dx;
        this.y += dy;
        clampInsideCanvas();
    }

    // Shifts the shape (without resizing it) so its bounding box stays
    // inside the canvas. A shape wider/taller than the canvas itself is
    // pinned to the top-left corner; resize() rejects sizes that big.
    public void clampInsideCanvas() {
        double width = getMaxX() - getMinX();
        double height = getMaxY() - getMinY();
        double shiftX = 0;
        double shiftY = 0;

        if (width >= CANVAS_WIDTH) {
            shiftX = -getMinX();
        } else if (getMinX() < 0) {
            shiftX = -getMinX();
        } else if (getMaxX() > CANVAS_WIDTH) {
            shiftX = CANVAS_WIDTH - getMaxX();
        }

        if (height >= CANVAS_HEIGHT) {
            shiftY = -getMinY();
        } else if (getMinY() < 0) {
            shiftY = -getMinY();
        } else if (getMaxY() > CANVAS_HEIGHT) {
            shiftY = CANVAS_HEIGHT - getMaxY();
        }

        this.x += shiftX;
        this.y += shiftY;
    }

    // Clamps one mouse coordinate into the canvas area
    protected static double clampX(double v) {
        return Math.max(0, Math.min(CANVAS_WIDTH, v));
    }

    protected static double clampY(double v) {
        return Math.max(0, Math.min(CANVAS_HEIGHT, v));
    }

    @Override
    public void setFill(Color fill) {
        this.fillColor = fill;
    }

    @Override
    public void setStroke(Color stroke) {
        this.strokeColor = stroke;
    }

    public void setStrokeWidth(double strokeWidth) {
        if (strokeWidth > 0) {
            this.strokeWidth = strokeWidth;
        }
    }

    @Override
    public boolean isSelected() {
        return selected;
    }

    @Override
    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public int getId() {
        return id;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public Color getFillColor() {
        return fillColor;
    }

    public Color getStrokeColor() {
        return strokeColor;
    }

    public double getStrokeWidth() {
        return strokeWidth;
    }

    public double getCenterX() {
        return (getMinX() + getMaxX()) / 2.0;
    }

    public double getCenterY() {
        return (getMinY() + getMaxY()) / 2.0;
    }

    // Draws a solid selection box around a selected shape.
    // (Solid on purpose: JavaFX dashed-stroke rendering can crash while
    // resizing and freeze the window, so no dashed line is used anywhere.)
    public void drawSelectionBox(GraphicsContext gc) {
        if (!selected) {
            return;
        }
        double minX = getMinX() - 4;
        double minY = getMinY() - 4;
        double w = (getMaxX() - getMinX()) + 8;
        double h = (getMaxY() - getMinY()) + 8;

        if (!Double.isFinite(minX) || !Double.isFinite(minY)
                || !Double.isFinite(w) || !Double.isFinite(h) || w <= 0 || h <= 0) {
            return;
        }
        gc.save();
        gc.setStroke(Color.DODGERBLUE);
        gc.setLineWidth(1.5);
        gc.strokeRect(minX, minY, w, h);
        gc.restore();

        drawHandle(gc, minX, minY);
        drawHandle(gc, minX + w, minY);
        drawHandle(gc, minX, minY + h);
        drawHandle(gc, minX + w, minY + h);
    }

    private void drawHandle(GraphicsContext gc, double hx, double hy) {
        double half = HANDLE_SIZE / 2.0;
        gc.setFill(Color.WHITE);
        gc.fillRect(hx - half, hy - half, HANDLE_SIZE, HANDLE_SIZE);
        gc.setStroke(Color.DODGERBLUE);
        gc.setLineWidth(1.5);
        gc.strokeRect(hx - half, hy - half, HANDLE_SIZE, HANDLE_SIZE);
    }

    public boolean isOnResizeHandle(double px, double py) {
        return getHandleAt(px, py) != null;
    }

    // Returns WHICH corner handle is under the point, or null if none.
    // This tells the resize code which corner to move (and which opposite
    // corner must stay fixed).
    public ResizeCorner getHandleAt(double px, double py) {
        if (!selected) {
            return null;
        }
        double minX = getMinX() - 4;
        double minY = getMinY() - 4;
        double maxX = getMaxX() + 4;
        double maxY = getMaxY() + 4;
        double hit = 10.0;

        if (Math.abs(px - minX) <= hit && Math.abs(py - minY) <= hit) {
            return ResizeCorner.TOP_LEFT;
        }
        if (Math.abs(px - maxX) <= hit && Math.abs(py - minY) <= hit) {
            return ResizeCorner.TOP_RIGHT;
        }
        if (Math.abs(px - minX) <= hit && Math.abs(py - maxY) <= hit) {
            return ResizeCorner.BOTTOM_LEFT;
        }
        if (Math.abs(px - maxX) <= hit && Math.abs(py - maxY) <= hit) {
            return ResizeCorner.BOTTOM_RIGHT;
        }
        return null;
    }

    // X of the corner opposite the dragged one (this edge never moves)
    protected double oppositeX(ResizeCorner corner) {
        return (corner == ResizeCorner.TOP_LEFT || corner == ResizeCorner.BOTTOM_LEFT) ? getMaxX() : getMinX();
    }

    // Y of the corner opposite the dragged one (this edge never moves)
    protected double oppositeY(ResizeCorner corner) {
        return (corner == ResizeCorner.TOP_LEFT || corner == ResizeCorner.TOP_RIGHT) ? getMaxY() : getMinY();
    }

    protected boolean isEastSide(ResizeCorner corner) {
        return corner == ResizeCorner.TOP_RIGHT || corner == ResizeCorner.BOTTOM_RIGHT;
    }

    protected boolean isSouthSide(ResizeCorner corner) {
        return corner == ResizeCorner.BOTTOM_LEFT || corner == ResizeCorner.BOTTOM_RIGHT;
    }

    // Shortest distance from point (px, py) to the segment (x1,y1)-(x2,y2).
    protected static double distanceToSegment(double px, double py, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double lenSq = dx * dx + dy * dy;
        double t = 0;
        if (lenSq > 0) {
            t = ((px - x1) * dx + (py - y1) * dy) / lenSq;
        }
        t = Math.max(0, Math.min(1, t));
        return Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
    }

    protected void validateFactor(double factor) throws InvalidShapeException {
        // NaN/Infinity must be rejected explicitly: comparisons with NaN are
        // all false, so without this check a NaN factor would silently
        // corrupt the shape size to NaN.
        if (!Double.isFinite(factor) || factor < 0.1 || factor > 10.0) {
            throw new InvalidShapeException("Resize factor must be between 0.1 and 10.0 (got " + factor + ")");
        }
    }

    protected static String colorToHex(Color color) {
        int r = (int) Math.round(color.getRed() * 255);
        int g = (int) Math.round(color.getGreen() * 255);
        int b = (int) Math.round(color.getBlue() * 255);
        return String.format("#%02X%02X%02X", r, g, b);
    }

    @Override
    public String toString() {
        return getType().getLabel() + " #" + id + " at (" + (int) x + ", " + (int) y + ")";
    }

    public abstract void draw(GraphicsContext gc);

    public abstract boolean contains(double px, double py);

    @Override
    public abstract void resize(double factor) throws InvalidShapeException;

    // Anchored resize: move ONE corner to (newX, newY) while the opposite
    // corner stays fixed. Used when dragging a selection-box corner handle.
    public abstract void resizeFromCorner(ResizeCorner corner, double newX, double newY)
            throws InvalidShapeException;

    // Sizes this shape from a mouse drag between two opposite corners
    public abstract void setBoundsFromDrag(double x1, double y1, double x2, double y2) throws InvalidShapeException;

    public abstract double getMinX();

    public abstract double getMinY();

    public abstract double getMaxX();

    public abstract double getMaxY();

    public abstract double area();

    public abstract ShapeType getType();

    public abstract String toFileLine();
}

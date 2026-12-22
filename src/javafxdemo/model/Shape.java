package javafxdemo.model;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafxdemo.enums.ShapeType;
import javafxdemo.exceptions.InvalidShapeException;
import javafxdemo.interfaces.Colorable;
import javafxdemo.interfaces.Movable;
import javafxdemo.interfaces.Resizable;
import javafxdemo.interfaces.Selectable;

public abstract class Shape implements Movable, Resizable, Colorable, Selectable {

    private static int nextId = 1;

    public static final double CANVAS_WIDTH = 1240.0;
    public static final double CANVAS_HEIGHT = 620.0;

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

    // Keep the shape inside the canvas boundaries
    public void clampInsideCanvas() {
        double shiftX = 0;
        double shiftY = 0;

        if (getMinX() < 0) {
            shiftX = -getMinX();
        } else if (getMaxX() > CANVAS_WIDTH) {
            shiftX = CANVAS_WIDTH - getMaxX();
        }

        if (getMinY() < 0) {
            shiftY = -getMinY();
        } else if (getMaxY() > CANVAS_HEIGHT) {
            shiftY = CANVAS_HEIGHT - getMaxY();
        }

        this.x += shiftX;
        this.y += shiftY;
    }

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

    // Draws a blue border around the shape when selected
    public void drawSelectionBox(GraphicsContext gc) {
        if (!selected) {
            return;
        }
        double minX = getMinX() - 4;
        double minY = getMinY() - 4;
        double w = (getMaxX() - getMinX()) + 8;
        double h = (getMaxY() - getMinY()) + 8;

        gc.save();
        gc.setStroke(Color.DODGERBLUE);
        gc.setLineWidth(1.5);
        gc.strokeRect(minX, minY, w, h);
        gc.restore();
    }

    protected void validateFactor(double factor) throws InvalidShapeException {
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

    public abstract void setBoundsFromDrag(double x1, double y1, double x2, double y2) throws InvalidShapeException;

    public abstract double getMinX();

    public abstract double getMinY();

    public abstract double getMaxX();

    public abstract double getMaxY();

    public abstract double area();

    public abstract ShapeType getType();

    public abstract String toFileLine();
}

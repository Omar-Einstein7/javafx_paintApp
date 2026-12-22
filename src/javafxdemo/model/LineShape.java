package javafxdemo.model;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafxdemo.enums.ShapeType;
import javafxdemo.exceptions.InvalidShapeException;

public class LineShape extends Shape {

    private double dx;
    private double dy;

    public LineShape(double x, double y, double dx, double dy,
            Color fillColor, Color strokeColor, double strokeWidth) throws InvalidShapeException {
        super(x, y, fillColor, strokeColor, strokeWidth);
        if (!Double.isFinite(dx) || !Double.isFinite(dy) || (dx == 0 && dy == 0)) {
            throw new InvalidShapeException("Line length must be greater than 0.");
        }
        this.dx = dx;
        this.dy = dy;
    }

    @Override
    public void draw(GraphicsContext gc) {
        gc.setStroke(strokeColor);
        gc.setLineWidth(strokeWidth);
        gc.strokeLine(x, y, x + dx, y + dy);

        drawSelectionBox(gc);
    }

    @Override
    public boolean contains(double px, double py) {
        double lenSq = dx * dx + dy * dy;
        double t = ((px - x) * dx + (py - y) * dy) / lenSq;
        t = Math.max(0, Math.min(1, t));
        double nearestX = x + t * dx;
        double nearestY = y + t * dy;
        return Math.hypot(px - nearestX, py - nearestY) <= 10.0;
    }

    @Override
    public void resize(double factor) throws InvalidShapeException {
        validateFactor(factor);
        double newDx = this.dx * factor;
        double newDy = this.dy * factor;
        if (Math.hypot(newDx, newDy) < 3.0) {
            throw new InvalidShapeException("Line length cannot be smaller than 3 px.");
        }
        if (Math.abs(newDx) > CANVAS_WIDTH || Math.abs(newDy) > CANVAS_HEIGHT) {
            throw new InvalidShapeException("Line would be larger than the canvas.");
        }
        this.dx = newDx;
        this.dy = newDy;
        clampInsideCanvas();
    }

    @Override
    public void setBoundsFromDrag(double x1, double y1, double x2, double y2) throws InvalidShapeException {
        x1 = clampX(x1);
        y1 = clampY(y1);
        x2 = clampX(x2);
        y2 = clampY(y2);
        double newDx = x2 - x1;
        double newDy = y2 - y1;
        if (newDx == 0 && newDy == 0) {
            throw new InvalidShapeException("Line length must be greater than 0.");
        }
        this.x = x1;
        this.y = y1;
        this.dx = newDx;
        this.dy = newDy;
        clampInsideCanvas();
    }

    @Override
    public double getMinX() {
        return Math.min(x, x + dx);
    }

    @Override
    public double getMinY() {
        return Math.min(y, y + dy);
    }

    @Override
    public double getMaxX() {
        return Math.max(x, x + dx);
    }

    @Override
    public double getMaxY() {
        return Math.max(y, y + dy);
    }

    @Override
    public double area() {
        return 0;
    }

    @Override
    public ShapeType getType() {
        return ShapeType.LINE;
    }

    @Override
    public String toFileLine() {
        return "LINE;" + x + ";" + y + ";" + dx + ";" + dy + ";"
                + colorToHex(fillColor) + ";" + colorToHex(strokeColor) + ";" + strokeWidth;
    }
}

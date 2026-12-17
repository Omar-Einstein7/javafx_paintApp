package javafxdemo.model;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafxdemo.enums.ResizeCorner;
import javafxdemo.enums.ShapeType;
import javafxdemo.exceptions.InvalidShapeException;

// Fifth shape added for extensibility (D3)
public class EllipseShape extends Shape {

    private double radiusX;
    private double radiusY;

    public EllipseShape(double x, double y, double radiusX, double radiusY,
            Color fillColor, Color strokeColor, double strokeWidth) throws InvalidShapeException {
        super(x, y, fillColor, strokeColor, strokeWidth);
        if (!Double.isFinite(radiusX) || !Double.isFinite(radiusY) || radiusX <= 0 || radiusY <= 0) {
            throw new InvalidShapeException("Ellipse radii must be greater than 0.");
        }
        this.radiusX = radiusX;
        this.radiusY = radiusY;
    }

    @Override
    public void draw(GraphicsContext gc) {
        double left = x - radiusX;
        double top = y - radiusY;

        gc.setFill(fillColor);
        gc.fillOval(left, top, radiusX * 2, radiusY * 2);

        gc.setStroke(strokeColor);
        gc.setLineWidth(strokeWidth);
        gc.strokeOval(left, top, radiusX * 2, radiusY * 2);

        drawSelectionBox(gc);
    }

    @Override
    public boolean contains(double px, double py) {
        double nx = (px - x) / radiusX;
        double ny = (py - y) / radiusY;
        return (nx * nx + ny * ny) <= 1.0;
    }

    @Override
    public void resize(double factor) throws InvalidShapeException {
        validateFactor(factor);
        double newRx = this.radiusX * factor;
        double newRy = this.radiusY * factor;
        if (newRx < 2.0 || newRy < 2.0) {
            throw new InvalidShapeException("Ellipse radii cannot be smaller than 2 px.");
        }
        if (newRx * 2 > CANVAS_WIDTH || newRy * 2 > CANVAS_HEIGHT) {
            throw new InvalidShapeException("Ellipse would be larger than the canvas.");
        }
        this.radiusX = newRx;
        this.radiusY = newRy;
        clampInsideCanvas();
    }

    @Override
    public void resizeFromCorner(ResizeCorner corner, double newX, double newY) throws InvalidShapeException {
        // The opposite corner (ox, oy) never moves; each radius follows
        // the mouse on its own axis, and the center shifts accordingly.
        // The dragged corner itself is clamped inside the canvas.
        newX = clampX(newX);
        newY = clampY(newY);
        double ox = oppositeX(corner);
        double oy = oppositeY(corner);
        this.radiusX = Math.min(CANVAS_WIDTH / 2.0, Math.max(MIN_SIZE / 2.0, Math.abs(newX - ox) / 2.0));
        this.radiusY = Math.min(CANVAS_HEIGHT / 2.0, Math.max(MIN_SIZE / 2.0, Math.abs(newY - oy) / 2.0));
        this.x = isEastSide(corner) ? ox + radiusX : ox - radiusX;
        this.y = isSouthSide(corner) ? oy + radiusY : oy - radiusY;
        clampInsideCanvas();
    }

    @Override
    public void setBoundsFromDrag(double x1, double y1, double x2, double y2) throws InvalidShapeException {
        x1 = clampX(x1);
        y1 = clampY(y1);
        x2 = clampX(x2);
        y2 = clampY(y2);
        double rx = Math.abs(x2 - x1) / 2.0;
        double ry = Math.abs(y2 - y1) / 2.0;
        if (rx <= 0 || ry <= 0) {
            throw new InvalidShapeException("Ellipse width and height must be greater than 0.");
        }
        this.radiusX = rx;
        this.radiusY = ry;
        this.x = Math.min(x1, x2) + rx;
        this.y = Math.min(y1, y2) + ry;
        clampInsideCanvas();
    }

    @Override
    public double getMinX() {
        return x - radiusX;
    }

    @Override
    public double getMinY() {
        return y - radiusY;
    }

    @Override
    public double getMaxX() {
        return x + radiusX;
    }

    @Override
    public double getMaxY() {
        return y + radiusY;
    }

    @Override
    public double area() {
        return Math.PI * radiusX * radiusY;
    }

    @Override
    public ShapeType getType() {
        return ShapeType.ELLIPSE;
    }

    @Override
    public String toFileLine() {
        return "ELLIPSE;" + x + ";" + y + ";" + radiusX + ";" + radiusY + ";"
                + colorToHex(fillColor) + ";" + colorToHex(strokeColor) + ";" + strokeWidth;
    }
}

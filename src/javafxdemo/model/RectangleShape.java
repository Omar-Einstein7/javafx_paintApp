package javafxdemo.model;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafxdemo.enums.ResizeCorner;
import javafxdemo.enums.ShapeType;
import javafxdemo.exceptions.InvalidShapeException;

public class RectangleShape extends Shape {

    private double width;
    private double height;

    public RectangleShape(double x, double y, double width, double height,
            Color fillColor, Color strokeColor, double strokeWidth) throws InvalidShapeException {
        super(x, y, fillColor, strokeColor, strokeWidth);
        if (!Double.isFinite(width) || !Double.isFinite(height) || width <= 0 || height <= 0) {
            throw new InvalidShapeException("Rectangle width and height must be greater than 0.");
        }
        this.width = width;
        this.height = height;
    }

    public double getWidth() {
        return width;
    }

    public double getHeight() {
        return height;
    }

    @Override
    public void draw(GraphicsContext gc) {
        gc.setFill(fillColor);
        gc.fillRect(x, y, width, height);

        gc.setStroke(strokeColor);
        gc.setLineWidth(strokeWidth);
        gc.strokeRect(x, y, width, height);

        drawSelectionBox(gc);
    }

    @Override
    public boolean contains(double px, double py) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    @Override
    public void resize(double factor) throws InvalidShapeException {
        validateFactor(factor);
        double newW = this.width * factor;
        double newH = this.height * factor;
        if (newW < 2.0 || newH < 2.0) {
            throw new InvalidShapeException("Rectangle size cannot be smaller than 2 px.");
        }
        if (newW > CANVAS_WIDTH || newH > CANVAS_HEIGHT) {
            throw new InvalidShapeException("Rectangle would be larger than the canvas.");
        }
        // Grow/shrink around the CENTER (same anchor as the other shapes
        // and as drag-resizing), not from the top-left corner
        double centerX = x + width / 2.0;
        double centerY = y + height / 2.0;
        this.width = newW;
        this.height = newH;
        this.x = centerX - newW / 2.0;
        this.y = centerY - newH / 2.0;
        clampInsideCanvas();
    }

    @Override
    public void resizeFromCorner(ResizeCorner corner, double newX, double newY) throws InvalidShapeException {
        // The opposite corner (ox, oy) never moves.
        // Only the dragged corner's edges follow the mouse.
        // The dragged corner itself is clamped inside the canvas.
        newX = clampX(newX);
        newY = clampY(newY);
        double ox = oppositeX(corner);
        double oy = oppositeY(corner);
        double w = Math.min(CANVAS_WIDTH, Math.max(MIN_SIZE, Math.abs(newX - ox)));
        double h = Math.min(CANVAS_HEIGHT, Math.max(MIN_SIZE, Math.abs(newY - oy)));
        this.x = isEastSide(corner) ? ox : ox - w;
        this.y = isSouthSide(corner) ? oy : oy - h;
        this.width = w;
        this.height = h;
        clampInsideCanvas();
    }

    @Override
    public void setBoundsFromDrag(double x1, double y1, double x2, double y2) throws InvalidShapeException {
        x1 = clampX(x1);
        y1 = clampY(y1);
        x2 = clampX(x2);
        y2 = clampY(y2);
        double w = Math.abs(x2 - x1);
        double h = Math.abs(y2 - y1);
        if (w <= 0 || h <= 0) {
            throw new InvalidShapeException("Rectangle width and height must be greater than 0.");
        }
        this.x = Math.min(x1, x2);
        this.y = Math.min(y1, y2);
        this.width = w;
        this.height = h;
        clampInsideCanvas();
    }

    @Override
    public double getMinX() {
        return x;
    }

    @Override
    public double getMinY() {
        return y;
    }

    @Override
    public double getMaxX() {
        return x + width;
    }

    @Override
    public double getMaxY() {
        return y + height;
    }

    @Override
    public double area() {
        return width * height;
    }

    @Override
    public ShapeType getType() {
        return ShapeType.RECTANGLE;
    }

    @Override
    public String toFileLine() {
        return "RECTANGLE;" + x + ";" + y + ";" + width + ";" + height + ";"
                + colorToHex(fillColor) + ";" + colorToHex(strokeColor) + ";" + strokeWidth;
    }
}

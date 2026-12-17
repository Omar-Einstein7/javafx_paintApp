package javafxdemo.model;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafxdemo.enums.ResizeCorner;
import javafxdemo.enums.ShapeType;
import javafxdemo.exceptions.InvalidShapeException;

public class TriangleShape extends Shape {

    private double width;
    private double height;

    public TriangleShape(double x, double y, double width, double height,
            Color fillColor, Color strokeColor, double strokeWidth) throws InvalidShapeException {
        super(x, y, fillColor, strokeColor, strokeWidth);
        if (!Double.isFinite(width) || !Double.isFinite(height) || width <= 0 || height <= 0) {
            throw new InvalidShapeException("Triangle width and height must be greater than 0.");
        }
        this.width = width;
        this.height = height;
    }

    @Override
    public void draw(GraphicsContext gc) {
        double[] xs = { x, x - width / 2, x + width / 2 };
        double[] ys = { y - height / 2, y + height / 2, y + height / 2 };

        gc.setFill(fillColor);
        gc.fillPolygon(xs, ys, 3);

        gc.setStroke(strokeColor);
        gc.setLineWidth(strokeWidth);
        gc.strokePolygon(xs, ys, 3);

        drawSelectionBox(gc);
    }

    @Override
    public boolean contains(double px, double py) {
        double x1 = x;
        double y1 = y - height / 2;
        double x2 = x - width / 2;
        double y2 = y + height / 2;
        double x3 = x + width / 2;
        double y3 = y + height / 2;

        double total = triangleArea(x1, y1, x2, y2, x3, y3);
        double a1 = triangleArea(px, py, x2, y2, x3, y3);
        double a2 = triangleArea(x1, y1, px, py, x3, y3);
        double a3 = triangleArea(x1, y1, x2, y2, px, py);
        return Math.abs(total - (a1 + a2 + a3)) < 0.5;
    }

    private double triangleArea(double x1, double y1, double x2, double y2, double x3, double y3) {
        return Math.abs((x1 * (y2 - y3) + x2 * (y3 - y1) + x3 * (y1 - y2)) / 2.0);
    }

    @Override
    public void resize(double factor) throws InvalidShapeException {
        validateFactor(factor);
        double newW = this.width * factor;
        double newH = this.height * factor;
        if (newW < 2.0 || newH < 2.0) {
            throw new InvalidShapeException("Triangle size cannot be smaller than 2 px.");
        }
        if (newW > CANVAS_WIDTH || newH > CANVAS_HEIGHT) {
            throw new InvalidShapeException("Triangle would be larger than the canvas.");
        }
        this.width = newW;
        this.height = newH;
        clampInsideCanvas();
    }

    @Override
    public void resizeFromCorner(ResizeCorner corner, double newX, double newY) throws InvalidShapeException {
        // The opposite corner (ox, oy) never moves; width/height follow
        // the mouse and the center shifts to keep the fixed edges in place.
        // The dragged corner itself is clamped inside the canvas.
        newX = clampX(newX);
        newY = clampY(newY);
        double ox = oppositeX(corner);
        double oy = oppositeY(corner);
        this.width = Math.min(CANVAS_WIDTH, Math.max(MIN_SIZE, Math.abs(newX - ox)));
        this.height = Math.min(CANVAS_HEIGHT, Math.max(MIN_SIZE, Math.abs(newY - oy)));
        this.x = isEastSide(corner) ? ox + width / 2.0 : ox - width / 2.0;
        this.y = isSouthSide(corner) ? oy + height / 2.0 : oy - height / 2.0;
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
            throw new InvalidShapeException("Triangle width and height must be greater than 0.");
        }
        double left = Math.min(x1, x2);
        double top = Math.min(y1, y2);
        this.width = w;
        this.height = h;
        this.x = left + w / 2.0;
        this.y = top + h / 2.0;
        clampInsideCanvas();
    }

    @Override
    public double getMinX() {
        return x - width / 2.0;
    }

    @Override
    public double getMinY() {
        return y - height / 2.0;
    }

    @Override
    public double getMaxX() {
        return x + width / 2.0;
    }

    @Override
    public double getMaxY() {
        return y + height / 2.0;
    }

    @Override
    public double area() {
        return 0.5 * width * height;
    }

    @Override
    public ShapeType getType() {
        return ShapeType.TRIANGLE;
    }

    @Override
    public String toFileLine() {
        return "TRIANGLE;" + x + ";" + y + ";" + width + ";" + height + ";"
                + colorToHex(fillColor) + ";" + colorToHex(strokeColor) + ";" + strokeWidth;
    }
}

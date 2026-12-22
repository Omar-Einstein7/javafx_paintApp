package javafxdemo.model;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafxdemo.enums.ShapeType;
import javafxdemo.exceptions.InvalidShapeException;

public class CircleShape extends Shape {

    private double radius;

    public CircleShape(double x, double y, double radius, Color fillColor, Color strokeColor, double strokeWidth)
            throws InvalidShapeException {
        super(x, y, fillColor, strokeColor, strokeWidth);
        if (!Double.isFinite(radius) || radius <= 0) {
            throw new InvalidShapeException("Circle radius must be greater than 0.");
        }
        this.radius = radius;
    }

    public double getRadius() {
        return radius;
    }

    @Override
    public void draw(GraphicsContext gc) {
        double left = x - radius;
        double top = y - radius;
        double diameter = radius * 2;

        gc.setFill(fillColor);
        gc.fillOval(left, top, diameter, diameter);

        gc.setStroke(strokeColor);
        gc.setLineWidth(strokeWidth);
        gc.strokeOval(left, top, diameter, diameter);

        drawSelectionBox(gc);
    }

    @Override
    public boolean contains(double px, double py) {
        double dx = px - x;
        double dy = py - y;
        return (dx * dx + dy * dy) <= (radius * radius);
    }

    @Override
    public void resize(double factor) throws InvalidShapeException {
        validateFactor(factor);
        double newRadius = this.radius * factor;
        if (newRadius < 2.0) {
            throw new InvalidShapeException("Circle radius cannot be smaller than 2 px.");
        }
        if (newRadius * 2 > CANVAS_WIDTH || newRadius * 2 > CANVAS_HEIGHT) {
            throw new InvalidShapeException("Circle would be larger than the canvas.");
        }
        this.radius = newRadius;
        clampInsideCanvas();
    }

    @Override
    public void setBoundsFromDrag(double x1, double y1, double x2, double y2) throws InvalidShapeException {
        x1 = clampX(x1);
        y1 = clampY(y1);
        x2 = clampX(x2);
        y2 = clampY(y2);
        double r = Math.hypot(x2 - x1, y2 - y1);
        if (r <= 0) {
            throw new InvalidShapeException("Circle radius must be greater than 0.");
        }
        this.x = x1;
        this.y = y1;
        this.radius = Math.min(r, CANVAS_HEIGHT / 2.0);
        clampInsideCanvas();
    }

    @Override
    public double getMinX() {
        return x - radius;
    }

    @Override
    public double getMinY() {
        return y - radius;
    }

    @Override
    public double getMaxX() {
        return x + radius;
    }

    @Override
    public double getMaxY() {
        return y + radius;
    }

    @Override
    public double area() {
        return Math.PI * radius * radius;
    }

    @Override
    public ShapeType getType() {
        return ShapeType.CIRCLE;
    }

    @Override
    public String toFileLine() {
        return "CIRCLE;" + x + ";" + y + ";" + radius + ";"
                + colorToHex(fillColor) + ";" + colorToHex(strokeColor) + ";" + strokeWidth;
    }
}

package javafxdemo.model;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafxdemo.enums.ResizeCorner;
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
    public void resizeFromCorner(ResizeCorner corner, double newX, double newY) throws InvalidShapeException {
        // The opposite corner (ox, oy) never moves. A circle must stay
        // round, so the radius comes from the larger dragged distance
        // and the center shifts to keep the opposite edges in place.
        // The dragged corner itself is clamped inside the canvas.
        newX = clampX(newX);
        newY = clampY(newY);
        double ox = oppositeX(corner);
        double oy = oppositeY(corner);
        double r = Math.min(CANVAS_HEIGHT / 2.0,
                Math.max(MIN_SIZE / 2.0, Math.max(Math.abs(newX - ox), Math.abs(newY - oy)) / 2.0));
        this.radius = r;
        this.x = isEastSide(corner) ? ox + r : ox - r;
        this.y = isSouthSide(corner) ? oy + r : oy - r;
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
        // A long diagonal drag must not make a circle bigger than the
        // canvas: cap the diameter at the canvas height (the smaller side)
        r = Math.min(r, CANVAS_HEIGHT / 2.0);
        this.x = x1;
        this.y = y1;
        this.radius = r;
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

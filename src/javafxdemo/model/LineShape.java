package javafxdemo.model;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafxdemo.enums.ResizeCorner;
import javafxdemo.enums.ShapeType;
import javafxdemo.exceptions.InvalidShapeException;

public class LineShape extends Shape {

    // Offset from (x, y) to the end point (x + dx, y + dy)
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
        // A line has no area, so "inside" means close to the segment
        return distanceToSegment(px, py, x, y, x + dx, y + dy) <= HIT_TOLERANCE;
    }

    // A zero-width line's corner handles overlap each other, so grabbing
    // near either ENDPOINT also counts as grabbing that end's corner.
    // This makes a thin line resizable by pulling its ends directly.
    @Override
    public ResizeCorner getHandleAt(double px, double py) {
        if (!selected) {
            return null;
        }
        double distToStart = Math.hypot(px - x, py - y);
        double distToEnd = Math.hypot(px - (x + dx), py - (y + dy));
        if (Math.min(distToStart, distToEnd) <= 12.0) {
            boolean grabbedStart = distToStart <= distToEnd;
            double grabbedX = grabbedStart ? x : x + dx;
            double grabbedY = grabbedStart ? y : y + dy;
            double otherX = grabbedStart ? x + dx : x;
            double otherY = grabbedStart ? y + dy : y;
            boolean isTop = grabbedY <= otherY;
            boolean isLeft = grabbedX <= otherX;
            if (isTop) {
                return isLeft ? ResizeCorner.TOP_LEFT : ResizeCorner.TOP_RIGHT;
            }
            return isLeft ? ResizeCorner.BOTTOM_LEFT : ResizeCorner.BOTTOM_RIGHT;
        }
        return super.getHandleAt(px, py);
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
        // Grow/shrink around the line CENTER (midpoint of the endpoints),
        // not from the start point, same anchor as the other shapes
        double centerX = x + dx / 2.0;
        double centerY = y + dy / 2.0;
        this.x = centerX - newDx / 2.0;
        this.y = centerY - newDy / 2.0;
        this.dx = newDx;
        this.dy = newDy;
        clampInsideCanvas();
    }

    @Override
    public void resizeFromCorner(ResizeCorner corner, double newX, double newY) throws InvalidShapeException {
        // A line has two endpoints: the endpoint nearest the dragged
        // corner follows the mouse, the other endpoint never moves.
        // The dragged corner itself is clamped inside the canvas.
        newX = clampX(newX);
        newY = clampY(newY);
        double cornerX = isEastSide(corner) ? getMaxX() : getMinX();
        double cornerY = isSouthSide(corner) ? getMaxY() : getMinY();
        double distToStart = Math.hypot(cornerX - x, cornerY - y);
        double distToEnd = Math.hypot(cornerX - (x + dx), cornerY - (y + dy));
        boolean dragStart = distToStart <= distToEnd;

        double fixedX = dragStart ? x + dx : x;
        double fixedY = dragStart ? y + dy : y;

        // Keep at least MIN_SIZE length, in the direction of the mouse
        double moveDx = newX - fixedX;
        double moveDy = newY - fixedY;
        double len = Math.hypot(moveDx, moveDy);
        if (len == 0) {
            moveDx = MIN_SIZE;
            moveDy = 0;
        } else if (len < MIN_SIZE) {
            double scale = MIN_SIZE / len;
            moveDx *= scale;
            moveDy *= scale;
        }
        double draggedX = fixedX + moveDx;
        double draggedY = fixedY + moveDy;

        if (dragStart) {
            this.x = draggedX;
            this.y = draggedY;
            this.dx = fixedX - draggedX;
            this.dy = fixedY - draggedY;
        } else {
            this.dx = draggedX - x;
            this.dy = draggedY - y;
        }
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

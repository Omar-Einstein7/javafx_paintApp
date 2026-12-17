package javafxdemo.model;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafxdemo.interfaces.Colorable;
import javafxdemo.interfaces.Movable;

// Non-shape class that implements Movable and Colorable
public class TextLabel implements Movable, Colorable {

    private String text;
    private double x;
    private double y;
    private Color fillColor;
    private Color strokeColor;

    public TextLabel(String text, double x, double y, Color fillColor, Color strokeColor) {
        this.text = text;
        this.x = x;
        this.y = y;
        this.fillColor = fillColor;
        this.strokeColor = strokeColor;
    }

    @Override
    public void moveBy(double dx, double dy) {
        x += dx;
        y += dy;
    }

    @Override
    public void setFill(Color fill) {
        this.fillColor = fill;
    }

    @Override
    public void setStroke(Color stroke) {
        this.strokeColor = stroke;
    }

    public void draw(GraphicsContext gc) {
        gc.setFont(Font.font(14));
        gc.setFill(fillColor);
        gc.fillText(text, x, y);
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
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
}


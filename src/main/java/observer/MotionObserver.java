package observer;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

public final class MotionObserver extends ObserverComponent {
    private static final int PERIOD = 20;
    private final DoubleProperty phase = new SimpleDoubleProperty();
    private final Rectangle shape = new Rectangle(32, 32, Color.BLACK);
    private final Pane track = new Pane(shape);
    private Timeline interpolation;

    public MotionObserver(Subject subject) {
        super(subject, "Движение фигуры");
        track.setPrefHeight(64); track.setMinHeight(64);
        shape.setY(16);
        shape.xProperty().bind(phase.multiply(track.widthProperty().subtract(48)).add(8));
        getChildren().addAll(new Label("Период: " + PERIOD + " с"), track, detail);
        initializeComponent();
    }

    @Override public void update() {
        if (!isComponentRunning()) return;
        elapsedSeconds++;
        double previousPosition = phase.get();
        refresh();
        double position = phase.get();
        if (position > 0) {
            phase.set(previousPosition);
            interpolation = new Timeline(new KeyFrame(Duration.millis(250),
                    new KeyValue(phase, position, javafx.animation.Interpolator.LINEAR)));
            interpolation.play();
        }
    }

    @Override protected void refresh() {
        if (interpolation != null) interpolation.stop();
        int seconds = elapsedSeconds % PERIOD;
        double position = (double) seconds / PERIOD;
        phase.set(position);
        detail.setText(isComponentRunning() ? "Своё время: " + elapsedSeconds + " с · цикл "
                + (elapsedSeconds / PERIOD + 1) + " · " + seconds + " / " + PERIOD + " с"
                : "Остановлено · своё время: " + elapsedSeconds + " с");
    }
    @Override protected void onLocalReset() { if (interpolation != null) interpolation.stop(); }
    @Override public void pauseOutput() { refresh(); }
    @Override protected void onDisabled() {
        refresh();
    }
    double currentPhase() { return phase.get(); }
}

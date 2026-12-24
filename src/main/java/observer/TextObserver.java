package observer;

import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

public final class TextObserver extends ObserverComponent {
    private final Label message = new Label();
    private final Circle indicator = new Circle(7, Color.BLACK);

    public TextObserver(Subject subject) {
        super(subject, "Текстовый счётчик");
        HBox state = new HBox(10, indicator, message);
        state.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        getChildren().add(state);
        initializeComponent();
    }

    @Override public void update() {
        if (!isComponentRunning()) return;
        elapsedSeconds++;
        refresh();
    }
    @Override protected void refresh() {
        message.setText("Прошло " + elapsedSeconds + " с");
        indicator.setOpacity(isComponentRunning() ? 1 : 0.2);
    }
    @Override protected void onLocalReset() { }
    @Override public void pauseOutput() { indicator.setOpacity(0.35); }
    @Override protected void onDisabled() {
        refresh();
    }
    String displayedText() { return message.getText(); }
}

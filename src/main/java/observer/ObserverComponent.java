package observer;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

public abstract class ObserverComponent extends VBox implements IObserver, AutoCloseable {
    private final Subject subject;
    protected int elapsedSeconds;
    protected final Label detail = new Label();
    private final Label status = new Label("Остановлено");
    private final Button startButton = new Button("Запустить");
    private final Button stopButton = new Button("Остановить");
    private boolean running;

    protected ObserverComponent(Subject subject, String title) {
        this.subject = subject;
        setSpacing(8);
        setPadding(new Insets(8));
        Label heading = new Label(title);
        detail.setWrapText(true);
        startButton.setId("device-start");
        stopButton.setId("device-stop");
        startButton.setOnAction(event -> startComponent());
        stopButton.setOnAction(event -> stopComponent());
        Button reset = new Button("Сбросить");
        reset.setId("device-reset");
        reset.setOnAction(event -> resetLocalTime());
        FlowPane actions = new FlowPane(5, 5, startButton, stopButton, reset);
        getChildren().addAll(heading, new Separator(), status, actions);
        refreshControls();
    }

    protected final void initializeComponent() { refresh(); }

    public final void startComponent() {
        if (running) return;
        running = true;
        subject.attach(this);
        refreshControls();
        refresh();
    }

    public final void stopComponent() {
        if (!running) return;
        subject.detach(this);
        running = false;
        refreshControls();
        onDisabled();
    }

    protected final boolean isComponentRunning() { return running; }

    private void refreshControls() {
        status.setText(running ? "Работает" : "Остановлено");
        startButton.setDisable(running);
        stopButton.setDisable(!running);
    }

    public final void resetLocalTime() {
        elapsedSeconds = 0;
        onLocalReset();
        refresh();
    }

    protected abstract void refresh();
    protected abstract void onLocalReset();
    public abstract void pauseOutput();
    protected abstract void onDisabled();
    @Override public void close() { stopComponent(); }
}

package observer;

import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import java.net.URL;

public final class MusicObserver extends ObserverComponent {
    private static final int SIGNAL_INTERVAL = 5;
    private final Label countdown = new Label();
    private final Rectangle indicator = new Rectangle(44, 24, Color.LIGHTGRAY);
    private MediaPlayer player;
    private int nextSignal;
    private int signalUntil = -1;
    private int playCount;
    private String mediaError;

    public MusicObserver(Subject subject) {
        super(subject, "Музыкальный сигнал");
        getChildren().addAll(new Label("Сигнал каждые " + SIGNAL_INTERVAL + " с"),
                new HBox(12, indicator, countdown), detail);
        URL bundled = MusicObserver.class.getResource("/audio/signal.wav");
        if (bundled != null) loadMedia(bundled.toExternalForm());
        else mediaError = "Не найден встроенный аудиофайл";
        nextSignal = SIGNAL_INTERVAL;
        initializeComponent();
    }

    private void loadMedia(String uri) {
        stopSound();
        if (player != null) player.dispose();
        player = null;
        mediaError = null;
        try {
            player = new MediaPlayer(new Media(uri));
            player.setVolume(0.35);
            player.setOnError(() -> {
                mediaError = "Ошибка аудио: " + player.getError().getMessage();
                stopSound();
                detail.setText(mediaError);
            });
        } catch (RuntimeException exception) { mediaError = "Не удалось открыть аудио: " + exception.getMessage(); }
    }

    @Override public void update() {
        if (!isComponentRunning()) return;
        elapsedSeconds++;
        if (signalUntil >= 0 && elapsedSeconds >= signalUntil) stopSound();
        if (elapsedSeconds >= nextSignal) {
            if (player != null && mediaError == null) {
                player.stop(); player.play(); playCount++;
                signalUntil = elapsedSeconds + 2;
                indicator.setFill(Color.GREEN);
            }
            nextSignal = elapsedSeconds + SIGNAL_INTERVAL;
        }
        refresh();
    }

    @Override protected void refresh() {
        countdown.setText("Через " + Math.max(0, nextSignal - elapsedSeconds) + " с");
        detail.setText(!isComponentRunning() ? "Остановлено · своё время: " + elapsedSeconds + " с"
                : mediaError != null ? mediaError : signalUntil >= 0
                ? "Звучит сигнал · запусков: " + playCount
                : "Своё время: " + elapsedSeconds + " с");
    }

    private void stopSound() {
        if (player != null) player.stop();
        signalUntil = -1;
        indicator.setFill(Color.LIGHTGRAY);
    }
    @Override protected void onDisabled() {
        stopSound(); refresh();
    }
    @Override protected void onLocalReset() { stopSound(); nextSignal = SIGNAL_INTERVAL; }
    @Override public void pauseOutput() { stopSound(); refresh(); }
    @Override public void close() { super.close(); if (player != null) player.dispose(); }
    int playCount() { return playCount; }
    boolean mediaReady() { return player != null && mediaError == null && player.getStatus() != MediaPlayer.Status.UNKNOWN; }
}

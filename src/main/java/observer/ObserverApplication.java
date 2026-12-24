package observer;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.animation.PauseTransition;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

public final class ObserverApplication extends Application {
    private TimeServer server;
    private TextObserver text;
    private MusicObserver music;
    private MotionObserver motion;
    private int serverSeconds;

    @Override public void start(Stage stage) {
        server = new TimeServer();
        Label title = new Label("Наблюдатель");
        Label clock = new Label("0 с");
        Label status = new Label("Неактивен");
        Button start = new Button("Запуск сервера"); start.setId("start");
        Button stop = new Button("Стоп сервера"); stop.setId("stop");
        Button reset = new Button("Сброс сервера"); reset.setId("reset");
        Runnable refreshControls = () -> {
            status.setText(server.isRunning() ? "Активен" : "Неактивен");
            start.setDisable(server.isRunning()); stop.setDisable(!server.isRunning());
        };
        start.setOnAction(event -> { server.start(); refreshControls.run(); });
        stop.setOnAction(event -> {
            server.stop(); text.pauseOutput(); music.pauseOutput(); motion.pauseOutput();
            refreshControls.run();
        });
        reset.setOnAction(event -> { server.reset(); serverSeconds = 0; clock.setText("0 с"); });
        server.attach(() -> { serverSeconds++; clock.setText(serverSeconds + " с"); });
        stop.setDisable(true);
        HBox actions = new HBox(5, start, stop, reset);
        actions.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox serverPanel = new HBox(10, new Label("Сервер времени:"), status, clock, actions);
        serverPanel.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        text = new TextObserver(server); music = new MusicObserver(server); motion = new MotionObserver(server);
        GridPane components = new GridPane(); components.setHgap(10);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / 3); column.setHgrow(Priority.ALWAYS);
            components.getColumnConstraints().add(column);
        }
        components.addRow(0, text, music, motion);
        VBox content = new VBox(10, title, serverPanel, new Separator(), components);
        content.setPadding(new Insets(8));
        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true);
        Scene scene = new Scene(scroll, 900, 360);
        stage.setTitle("Observer — Наблюдатель | Task 7"); stage.setScene(scene);
        stage.setMinWidth(820); stage.setMinHeight(330); stage.show();
        if (getParameters().getRaw().contains("--smoke-test")) smokeTest(scene);
        else { server.start(); refreshControls.run(); }
    }

    private void smokeTest(Scene scene) {
        PauseTransition wait = new PauseTransition(Duration.seconds(1));
        wait.setOnFinished(event -> {
            try {
                check(music.mediaReady(), "MediaPlayer загрузил встроенный WAV");
                check(text.elapsedSeconds == 0 && music.elapsedSeconds == 0 && motion.elapsedSeconds == 0,
                        "Устройства начинают с нулевого отсчёта");
                ObserverComponent[] devices = {text, music, motion};
                server.notifyAllObserver();
                for (ObserverComponent device : devices) {
                    check(!device.isComponentRunning() && device.elapsedSeconds == 0,
                            "Устройство изначально остановлено: " + device.getClass().getSimpleName());
                    pressDeviceButton(device, "start");
                    check(device.isComponentRunning() && device.lookup("#device-start").isDisabled()
                            && !device.lookup("#device-stop").isDisabled(), "Кнопки отражают состояние запуска");
                    for (int i = 0; i < 3; i++) server.notifyAllObserver();
                    check(device.elapsedSeconds == 3, "Собственная кнопка запуска включает отсчёт");
                    for (ObserverComponent other : devices) {
                        if (other != device) check(other.elapsedSeconds == 0, "Другие устройства не запускаются");
                    }
                    pressDeviceButton(device, "stop");
                    for (int i = 0; i < 2; i++) server.notifyAllObserver();
                    check(!device.isComponentRunning() && device.elapsedSeconds == 3
                            && !device.lookup("#device-start").isDisabled()
                            && device.lookup("#device-stop").isDisabled(), "Стоп сохраняет своё время");
                    pressDeviceButton(device, "reset");
                    check(device.elapsedSeconds == 0 && !device.isComponentRunning(),
                            "Сброс остановленного устройства не запускает его");
                    pressDeviceButton(device, "start");
                    server.notifyAllObserver();
                    pressDeviceButton(device, "reset");
                    check(device.elapsedSeconds == 0 && device.isComponentRunning(),
                            "Сброс работающего устройства сохраняет режим работы");
                    pressDeviceButton(device, "stop");
                    device.update();
                    check(device.elapsedSeconds == 0, "Остановленное устройство игнорирует обновления");
                }
                for (ObserverComponent device : devices) pressDeviceButton(device, "start");
                for (int i = 0; i < 5; i++) server.notifyAllObserver();
                motion.pauseOutput();
                check(text.displayedText().equals("Прошло 5 с"), "Текстовый компонент сам считает уведомления");
                check(Math.abs(motion.currentPhase() - 0.25) < 0.001, "Положение зависит от собственного времени: 5/20");
                check(music.playCount() == 1, "Сигнал запускается через 5 собственных тиков");
                pressDeviceButton(text, "stop");
                for (int i = 0; i < 2; i++) server.notifyAllObserver();
                check(text.elapsedSeconds == 5 && motion.elapsedSeconds == 7,
                        "Отключённый счётчик не меняется, другие устройства работают");
                pressDeviceButton(text, "start");
                check(text.elapsedSeconds == 5, "Повторная подписка сохраняет своё время");
                server.notifyAllObserver();
                check(text.elapsedSeconds == 6 && music.elapsedSeconds == 8 && motion.elapsedSeconds == 8,
                        "Устройства имеют независимые значения времени");
                pressDeviceButton(music, "stop");
                for (int i = 0; i < 3; i++) server.notifyAllObserver();
                pressDeviceButton(music, "start");
                check(music.elapsedSeconds == 8 && music.playCount() == 1,
                        "Музыкальный компонент не засчитывает пропущенные тики");
                for (int i = 0; i < 2; i++) server.notifyAllObserver();
                check(music.elapsedSeconds == 10 && music.playCount() == 2,
                        "Музыкальный сигнал продолжает собственный отсчёт после подключения");
                pressDeviceButton(motion, "reset");
                check(motion.currentPhase() == 0 && text.elapsedSeconds == 11 && music.elapsedSeconds == 10,
                        "Сброс одного устройства не меняет остальные");
                server.reset(); server.start(); server.stop();
                check(text.elapsedSeconds == 11 && music.elapsedSeconds == 10 && motion.elapsedSeconds == 0,
                        "Запуск, остановка и сброс сервера не создают ложных тиков");
                for (int i = 0; i < 20; i++) server.notifyAllObserver();
                check(motion.elapsedSeconds == 20 && motion.currentPhase() == 0,
                        "Движение повторяется через 20 собственных секунд");
                TextObserver late = new TextObserver(server);
                check(late.elapsedSeconds == 0, "Новое устройство начинает с нуля");
                pressDeviceButton(late, "start");
                server.notifyAllObserver();
                check(late.elapsedSeconds == 1 && text.elapsedSeconds == 32,
                        "Поздно подключённое устройство считает независимо");
                late.close();
                ((Button) scene.lookup("#reset")).fire();
                check(serverSeconds == 0 && text.elapsedSeconds == 32 && music.elapsedSeconds == 31
                        && motion.elapsedSeconds == 21, "Кнопка сброса сервера не меняет счётчики устройств");
                for (ObserverComponent device : devices) {
                    pressDeviceButton(device, "stop"); pressDeviceButton(device, "reset");
                }
                scene.getRoot().applyCss(); scene.getRoot().layout();
                String screenshot = System.getProperty("observer.screenshot");
                if (screenshot != null) {
                    Path path = Path.of(screenshot).toAbsolutePath();
                    Files.createDirectories(path.getParent());
                    ImageIO.write(SwingFXUtils.fromFXImage(scene.snapshot(null), null), "png", path.toFile());
                }
                System.out.println("GUI SMOKE TEST PASSED");
                Platform.exit();
            } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
        });
        wait.play();
    }

    private static void pressDeviceButton(ObserverComponent device, String action) {
        ((Button) device.lookup("#device-" + action)).fire();
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
        System.out.println("PASS: " + message);
    }
    @Override public void stop() {
        if (server != null) server.close();
        if (text != null) text.close();
        if (music != null) music.close();
        if (motion != null) motion.close();
    }
}

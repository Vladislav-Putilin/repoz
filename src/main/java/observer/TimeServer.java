package observer;

import javafx.application.Platform;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Timer;
import java.util.TimerTask;
import java.util.function.Consumer;

public final class TimeServer implements Subject, AutoCloseable {
    private final List<IObserver> observers = new ArrayList<>();
    private final Consumer<Runnable> dispatcher;
    private final long period;
    private Timer timer;
    private long generation;
    private boolean running;

    public TimeServer() { this(Platform::runLater, 1000); }

    TimeServer(Consumer<Runnable> dispatcher, long period) {
        this.dispatcher = Objects.requireNonNull(dispatcher);
        if (period <= 0) throw new IllegalArgumentException("Период должен быть положительным");
        this.period = period;
    }

    public synchronized void start() {
        if (running) return;
        running = true;
        schedule();
    }

    private void schedule() {
        long token = ++generation;
        timer = new Timer("observer-time-server", true);
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override public void run() { dispatcher.accept(() -> tick(token)); }
        }, period, period);
    }

    private synchronized void tick(long token) {
        // Не исполнять уже поставленные в очередь тики после остановки/сброса.
        if (!running || generation != token) return;
        notifyAllObserver();
    }

    public synchronized void stop() {
        if (!running) return;
        cancelTimer();
        running = false;
    }

    private void cancelTimer() {
        generation++;
        if (timer != null) { timer.cancel(); timer = null; }
    }

    public synchronized void reset() {
        cancelTimer();
        if (running) schedule();
    }

    public synchronized boolean isRunning() { return running; }
    @Override public synchronized void attach(IObserver observer) {
        Objects.requireNonNull(observer);
        if (!observers.contains(observer)) observers.add(observer);
    }
    @Override public synchronized void detach(IObserver observer) { observers.remove(observer); }
    @Override public synchronized void notifyAllObserver() {
        for (IObserver observer : List.copyOf(observers)) observer.update();
    }
    @Override public synchronized void close() { stop(); observers.clear(); }
}

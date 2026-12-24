package observer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Проверки контракта Observer без сторонних библиотек. */
public final class TimeServerTest {
    public static void main(String[] args) throws Exception {
        try (TimeServer server = new TimeServer(Runnable::run, 60000)) {
            AtomicInteger first = new AtomicInteger();
            AtomicInteger second = new AtomicInteger();
            IObserver observer = first::incrementAndGet;
            server.attach(observer); server.attach(observer);
            check(first.get() == 0, "Подключение не создаёт тик");
            server.notifyAllObserver();
            check(first.get() == 1, "Повторная подписка не дублирует уведомления");
            server.attach(second::incrementAndGet);
            server.notifyAllObserver();
            check(first.get() == 2 && second.get() == 1, "Каждый наблюдатель ведёт собственный счёт");
            server.detach(observer);
            server.notifyAllObserver(); server.notifyAllObserver();
            check(first.get() == 2 && second.get() == 3, "Отписка не мешает другому наблюдателю");
            server.attach(observer);
            server.notifyAllObserver();
            check(first.get() == 3 && second.get() == 4, "Повторное подключение не догоняет чужое время");
            IObserver selfRemoving = new IObserver() {
                @Override public void update() { server.detach(this); }
            };
            server.attach(selfRemoving); server.notifyAllObserver(); server.notifyAllObserver();
            int beforeControls = first.get();
            server.start(); server.start(); server.reset(); server.stop();
            check(first.get() == beforeControls && !server.isRunning(),
                    "Запуск, остановка и сброс не выдаются за секундные тики");
        }
        try (TimeServer server = new TimeServer(Runnable::run, 30)) {
            AtomicInteger received = new AtomicInteger();
            CountDownLatch ticks = new CountDownLatch(3);
            server.attach(() -> { received.incrementAndGet(); ticks.countDown(); });
            server.start();
            check(ticks.await(3, TimeUnit.SECONDS), "Timer выполняет тики и уведомляет наблюдателей");
            server.stop(); int paused = received.get();
            Thread.sleep(100);
            check(received.get() == paused && !server.isRunning(), "После остановки тики не приходят");
        }
        List<Runnable> queue = new ArrayList<>();
        CountDownLatch queued = new CountDownLatch(1);
        try (TimeServer server = new TimeServer(task -> {
            synchronized (queue) { queue.add(task); }
            queued.countDown();
        }, 20)) {
            AtomicInteger received = new AtomicInteger();
            server.attach(received::incrementAndGet);
            server.start();
            check(queued.await(3, TimeUnit.SECONDS), "Созданы отложенные тики");
            server.stop();
            List<Runnable> stale;
            synchronized (queue) { stale = List.copyOf(queue); }
            stale.forEach(Runnable::run);
            check(received.get() == 0, "Остановка отменяет тики, уже ожидающие в очереди JavaFX");
            server.start(); server.reset(); stale.forEach(Runnable::run); server.stop();
            check(received.get() == 0, "Старые тики не доходят до устройств после сброса и перезапуска");
        }
        System.out.println("ALL MODEL TESTS PASSED");
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        System.out.println("PASS: " + message);
    }
}

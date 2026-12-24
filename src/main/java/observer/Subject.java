package observer;

public interface Subject {
    void notifyAllObserver();
    void attach(IObserver observer);
    void detach(IObserver observer);
}

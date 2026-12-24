package model;

import java.util.ArrayList;
import java.util.List;

public class ScheduleData {
    private final List<Pair> pairs = new ArrayList<>();

    public void add(Pair pair) {
        pairs.add(pair);
    }

    public List<Pair> getPairs() {
        return pairs;
    }

    public List<Pair> byDay(String dayOfWeek) {
        List<Pair> result = new ArrayList<>();
        for (Pair pair : pairs) {
            if (pair.getDayOfWeek().equalsIgnoreCase(dayOfWeek)) {
                result.add(pair);
            }
        }
        return result;
    }
}

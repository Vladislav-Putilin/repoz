package model;

import java.time.LocalTime;

public class Pair {
    private final String dayOfWeek;
    private final String subject;
    private final LocalTime start;
    private final LocalTime end;

    public Pair(String dayOfWeek, String subject, LocalTime start, LocalTime end) {
        this.dayOfWeek = dayOfWeek;
        this.subject = subject;
        this.start = start;
        this.end = end;
    }

    public String getDayOfWeek() {
        return dayOfWeek;
    }

    public String getSubject() {
        return subject;
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    @Override
    public String toString() {
        return start + " - " + end + " — " + subject;
    }
}

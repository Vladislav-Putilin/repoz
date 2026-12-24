package model;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

public class ScheduleModel {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private static final String[] DAYS = {
            "Понедельник",
            "Вторник",
            "Среда",
            "Четверг",
            "Пятница",
            "Суббота",
            "Воскресенье"
    };

    private final ScheduleData data;

    public ScheduleModel(ScheduleData data) {
        this.data = data;
    }

    public Pair findNextPair(LocalDateTime currentTime) {
        for (int offset = 0; offset < DAYS.length; offset++) {
            LocalDate date = currentTime.toLocalDate().plusDays(offset);
            String day = dayName(date.getDayOfWeek());
            List<Pair> pairs = data.byDay(day).stream()
                    .sorted(Comparator.comparing(Pair::getStart))
                    .toList();

            for (Pair pair : pairs) {
                if (offset > 0 || currentTime.toLocalTime().isBefore(pair.getEnd())) {
                    return pair;
                }
            }
        }
        return null;
    }

    public void printNearestPair(LocalDateTime currentTime) {
        Pair pair = findNextPair(currentTime);

        System.out.println("=== Оповещение о парах ===");
        System.out.println("Текущее время: " + currentTime.format(DATE_TIME_FORMATTER));
        System.out.println();

        if (pair == null) {
            System.out.println("Ближайшая пара не найдена");
            return;
        }

        System.out.println("Предмет: " + pair.getSubject());
        System.out.println("День: " + pair.getDayOfWeek());
        System.out.println("Время: " + pair.getStart() + " - " + pair.getEnd());
        System.out.println(formatTimeLeft(pair, currentTime));
    }

    private String formatTimeLeft(Pair pair, LocalDateTime currentTime) {
        LocalDate pairDate = dateForPair(pair, currentTime);
        LocalDateTime startDateTime = pairDate.atTime(pair.getStart());
        LocalDateTime endDateTime = pairDate.atTime(pair.getEnd());

        if (!currentTime.isBefore(startDateTime) && currentTime.isBefore(endDateTime)) {
            Duration duration = Duration.between(currentTime, endDateTime);
            return "До окончания: " + formatDuration(duration);
        }

        Duration duration = Duration.between(currentTime, startDateTime);
        return "До начала: " + formatDuration(duration);
    }

    private LocalDate dateForPair(Pair pair, LocalDateTime currentTime) {
        int today = currentTime.getDayOfWeek().getValue() - 1;
        int pairDay = dayIndex(pair.getDayOfWeek());
        int daysToAdd = (pairDay - today + DAYS.length) % DAYS.length;

        LocalDate result = currentTime.toLocalDate().plusDays(daysToAdd);
        if (daysToAdd == 0 && !currentTime.toLocalTime().isBefore(pair.getEnd())) {
            result = result.plusDays(DAYS.length);
        }
        return result;
    }

    private String formatDuration(Duration duration) {
        long minutesTotal = Math.max(0, duration.toMinutes());
        long hours = minutesTotal / 60;
        long minutes = minutesTotal % 60;
        return hours + " ч " + minutes + " мин";
    }

    private static String dayName(DayOfWeek dayOfWeek) {
        return DAYS[dayOfWeek.getValue() - 1];
    }

    private static int dayIndex(String day) {
        for (int i = 0; i < DAYS.length; i++) {
            if (DAYS[i].equalsIgnoreCase(day)) {
                return i;
            }
        }
        return 0;
    }
}

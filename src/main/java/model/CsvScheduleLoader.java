package model;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class CsvScheduleLoader {
    private static final String[] DAYS = {
            "Понедельник",
            "Вторник",
            "Среда",
            "Четверг",
            "Пятница",
            "Суббота"
    };

    public static ScheduleData load(String resourcePath) throws Exception {
        InputStream inputStream = CsvScheduleLoader.class
                .getClassLoader()
                .getResourceAsStream(resourcePath);

        if (inputStream == null) {
            throw new IllegalStateException("Ресурс не найден: " + resourcePath);
        }

        ScheduleData data = new ScheduleData();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            boolean header = true;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                if (header) {
                    header = false;
                    continue;
                }

                List<String> columns = splitCsv(line);
                if (columns.size() < DAYS.length + 1) {
                    continue;
                }

                LocalTime[] time = parseTime(columns.get(0));
                for (int i = 0; i < DAYS.length; i++) {
                    String subject = columns.get(i + 1).trim();
                    if (!subject.isEmpty()) {
                        data.add(new Pair(DAYS[i], subject, time[0], time[1]));
                    }
                }
            }
        }
        return data;
    }

    private static LocalTime[] parseTime(String value) {
        String[] parts = value.trim().split("-");
        return new LocalTime[] {
                LocalTime.parse(parts[0].trim()),
                LocalTime.parse(parts[1].trim())
        };
    }

    private static List<String> splitCsv(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                quoted = !quoted;
            } else if (ch == ',' && !quoted) {
                result.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }

        result.add(current.toString());
        return result;
    }
}

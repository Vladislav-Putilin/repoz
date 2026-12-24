import model.CsvScheduleLoader;
import model.ScheduleData;
import model.ScheduleModel;

import java.time.LocalDateTime;

public class Main {
    public static void main(String[] args) throws Exception {
        ScheduleData data = CsvScheduleLoader.load("schedule.csv");
        ScheduleModel model = new ScheduleModel(data);
        model.printNearestPair(LocalDateTime.now());
    }
}

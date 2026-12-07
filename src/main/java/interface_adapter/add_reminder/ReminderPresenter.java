package interface_adapter.add_reminder;

import use_case.add_reminder.AddReminderOutputBoundary;
import use_case.add_reminder.ReminderOutputData;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Formats reminders for a local time zone without accessing Swing. */
public final class ReminderPresenter implements AddReminderOutputBoundary {
    private final ReminderViewModel viewModel;
    private final DateTimeFormatter formatter;

    /** Creates a presenter that formats reminder times in the supplied display zone. */
    public ReminderPresenter(ReminderViewModel viewModel, ZoneId zone) {
        this.viewModel = viewModel;
        formatter = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss XXX", Locale.ROOT)
                .withZone(zone);
    }

    @Override
    public void present(List<ReminderOutputData> reminders, String message, boolean error) {
        List<ReminderViewModel.Row> rows = reminders.stream().map(item ->
                new ReminderViewModel.Row(item.id, List.of(item.satelliteName,
                        format(item.startTime), format(item.reminderTime),
                        String.format(Locale.ROOT, "%.4f, %.4f", item.latitude, item.longitude),
                        item.status))).collect(Collectors.toList());
        viewModel.update(rows, message, error);
    }

    @Override
    public void notifyDue(List<ReminderOutputData> reminders) {
        String message = reminders.stream().map(item -> item.satelliteName + " starts at "
                + format(item.startTime) + " (observer: " + item.latitude + ", "
                + item.longitude + ")").collect(Collectors.joining("\n"));
        viewModel.notifyDue(message);
    }

    private String format(long seconds) {
        return formatter.format(Instant.ofEpochSecond(seconds));
    }
}

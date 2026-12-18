package backend.model;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Represents a single timestamped system activity entry displayed on the dashboard. */
public class ActivityLogEntry {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("hh:mm a");

    private final String category;
    private final String message;
    private final String actor;
    private final LocalTime timestamp;

    public ActivityLogEntry(String category, String message, String actor, LocalTime timestamp) {
        this.category = category == null ? "INFO" : category;
        this.message = message == null ? "" : message;
        this.actor = actor == null ? "System" : actor;
        this.timestamp = timestamp == null ? LocalTime.now() : timestamp;
    }

    public String getCategory() { return category; }
    public String getMessage() { return message; }
    public String getActor() { return actor; }
    public LocalTime getTimestamp() { return timestamp; }
    public String getFormattedTime() { return timestamp.format(TIME_FORMAT); }
}

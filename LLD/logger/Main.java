import java.time.LocalDateTime;
import java.util.*;
import java.lang.*;
import java.util.concurrent.CopyOnWriteArraySet;

/*

    Logger:
        log(message):
        LogAppender.log(logMessage)

   interface LogAppender:
             FileAppender
             ConsoleAppender
             DatabaseAppender

   interface LogFormatter:
            format(String message, Timestamp, LogLevel)
            PlainTextFormatter
            JsonFormatter

 */
enum LogLevel {
    DEBUG, INFO, WARN, ERROR
}

final class LogMessage {
    private final String message;
    private final LogLevel level;
    private final LocalDateTime timestamp;

    public LogMessage(String message, LogLevel level) {
        this.message = message;
        this.level = level;
        this.timestamp = LocalDateTime.now();
    }

    public String getMessage() {
        return message;
    }

    public LogLevel getLevel() {
        return level;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}

interface LogFormatter {
    String format(LogMessage logMessage);
}

class PlainTextFormatter implements LogFormatter {

    @Override
    public String format(LogMessage logMessage) {
        return logMessage.getTimestamp() + " [" + logMessage.getLevel().name() + "] " + logMessage.getMessage();
    }
}

class JsonFormatter implements LogFormatter {

    @Override
    public String format(LogMessage logMessage) {
        // json
        return "json log placeholder";
    }
}

interface LogAppender {
    void log(LogMessage logMessage);
    void setFormatter(LogFormatter formatter);
}

class FileAppender implements LogAppender {
    private volatile LogFormatter formatter;

    public FileAppender(LogFormatter formatter) {this.formatter = formatter;}

    @Override
    public synchronized void log(LogMessage logMessage) {
        String formattedMessage = formatter.format(logMessage);
        // actual file writing logic
        System.out.println(formattedMessage);
    }

    @Override
    public void setFormatter(LogFormatter formatter) {
        this.formatter = formatter;
    }
}

class ConsoleAppender implements LogAppender {
    private volatile LogFormatter formatter;

    public ConsoleAppender(LogFormatter formatter) {this.formatter = formatter;}

    @Override
    public void log(LogMessage logMessage) {
        String formattedMessage = formatter.format(logMessage);
        System.out.println(formattedMessage);
    }

    @Override
    public void setFormatter(LogFormatter formatter) {
        this.formatter = formatter;
    }
}

class Logger {
    private volatile LogLevel minLogLevel = LogLevel.INFO;
    private static final Logger instance = new Logger();
    private final Set<LogAppender> logAppenders = new CopyOnWriteArraySet<>();

    private Logger() {
        logAppenders.add(new ConsoleAppender(new PlainTextFormatter()));
    }

    public static Logger getInstance() {
        return instance;
    }

    public void setMinLogLevel(LogLevel level) {
        minLogLevel = level;
    }

    public void addDestinationLogger(LogAppender appender) { logAppenders.add(appender);}

    public void log(LogLevel level, String message) {
        if (level.ordinal() < minLogLevel.ordinal()) {
            return;
        }

        LogMessage logMessage = new LogMessage(message, level);

        for (LogAppender appender : logAppenders) {
            appender.log(logMessage);
        }
    }

    public void debug(String message) {
        log(LogLevel.DEBUG, message);
    }

    public void info(String message) {
        log(LogLevel.INFO, message);
    }

    public void warn(String message) {
        log(LogLevel.WARN, message);
    }

    public void error(String message) {
        log(LogLevel.ERROR, message);
    }

    public void removeDestinationLogger(LogAppender appender) {
        logAppenders.remove(appender);
    }
}

public class Main {
    public static void main(String[] args) {
        Logger logger = Logger.getInstance();

        logger.info("Application started"); // Console only

        FileAppender fileAppender = new FileAppender(new PlainTextFormatter());

        logger.addDestinationLogger(fileAppender);

        logger.info("User logged in");      // Console + File
        fileAppender.setFormatter(new JsonFormatter());
        logger.error("Connection failed"); // Console + File

        logger.removeDestinationLogger(fileAppender);

        logger.info("Application stopped"); // Console only
    }
}

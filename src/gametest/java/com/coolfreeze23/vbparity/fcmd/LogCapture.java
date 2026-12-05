package com.coolfreeze23.vbparity.fcmd;

import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

/** Records what one logger writes while it is attached (the server logs messages sent to its own command source). */
final class LogCapture extends AbstractAppender implements AutoCloseable {
    final List<String> lines = new ArrayList<>();
    private final Logger logger;

    LogCapture(String loggerName) {
        super("vbp-fcmd-capture", null, null, true, Property.EMPTY_ARRAY);
        this.logger = (Logger) LogManager.getLogger(loggerName);
        start();
        this.logger.addAppender(this);
    }

    @Override
    public void append(LogEvent event) {
        synchronized (this.lines) {
            this.lines.add(event.getMessage().getFormattedMessage());
        }
    }

    @Override
    public void close() {
        this.logger.removeAppender(this);
        stop();
    }
}

package ua.kpi.comsys.streams;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class SecurityLogAnalyzer {

    public Optional<SecurityLog> findFirstCriticalEvent(Stream<SecurityLog> stream) {
        if (stream == null) {
            throw new IllegalArgumentException("stream cannot be null");
        }
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<SecurityLog> getLogsBeforeDeadline(Stream<SecurityLog> stream, LocalDateTime deadline) {
        if (stream == null) {
            throw new IllegalArgumentException("stream cannot be null");
        }
        if (deadline == null) {
            throw new IllegalArgumentException("deadline cannot be null");
        }
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<String> detectIpBursts(Stream<SecurityLog> stream, int burstThreshold, int maxIpsToReport) {
        if (stream == null) {
            throw new IllegalArgumentException("stream cannot be null");
        }
        if (burstThreshold <= 0) {
            throw new IllegalArgumentException("burstThreshold must be greater than 0");
        }
        if (maxIpsToReport <= 0) {
            throw new IllegalArgumentException("maxIpsToReport must be greater than 0");
        }
        throw new UnsupportedOperationException("Not implemented yet");
    }
}

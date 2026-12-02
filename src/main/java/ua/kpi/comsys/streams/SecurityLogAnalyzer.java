package ua.kpi.comsys.streams;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Gatherer;
import java.util.stream.Stream;

public class SecurityLogAnalyzer {

    public Optional<SecurityLog> findFirstCriticalEvent(Stream<SecurityLog> stream) {
        if (stream == null) {
            throw new IllegalArgumentException("stream cannot be null");
        }

        return stream
                .filter(Objects::nonNull)
                .filter(log -> "CRITICAL".equals(log.severityLevel()))
                .findFirst();
    }

    public List<SecurityLog> getLogsBeforeDeadline(Stream<SecurityLog> stream, LocalDateTime deadline) {
        if (stream == null) {
            throw new IllegalArgumentException("stream cannot be null");
        }
        if (deadline == null) {
            throw new IllegalArgumentException("deadline cannot be null");
        }

        return stream
                .takeWhile(log -> log != null && log.timestamp() != null && log.timestamp().isBefore(deadline))
                .toList();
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

        return stream
                .gather(ipBurstGatherer(burstThreshold, maxIpsToReport))
                .toList();
    }

    private Gatherer<SecurityLog, BurstState, String> ipBurstGatherer(int burstThreshold, int maxIpsToReport) {
        return Gatherer.ofSequential(
                BurstState::new,
                Gatherer.Integrator.of((state, log, downstream) -> {
                    if (downstream.isRejecting() || state.reportedCount >= maxIpsToReport) {
                        return false;
                    }

                    if (log == null || log.ipAddress() == null) {
                        state.reset();
                        return true;
                    }

                    String ip = log.ipAddress();
                    if (ip.equals(state.currentIp)) {
                        state.consecutiveCount++;
                    } else {
                        state.currentIp = ip;
                        state.consecutiveCount = 1;
                        state.alreadyReported = false;
                    }

                    if (state.consecutiveCount >= burstThreshold && !state.alreadyReported) {
                        state.alreadyReported = true;
                        state.reportedCount++;
                        boolean canContinue = downstream.push(ip);
                        return canContinue && state.reportedCount < maxIpsToReport;
                    }

                    return true;
                })
        );
    }

    private static final class BurstState {
        String currentIp;
        int consecutiveCount;
        boolean alreadyReported;
        int reportedCount;

        void reset() {
            currentIp = null;
            consecutiveCount = 0;
            alreadyReported = false;
        }
    }
}

package ua.kpi.comsys.streams;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityLogAnalyzerTest {

    private SecurityLogAnalyzer analyzer;
    private LocalDateTime baseTime;

    @BeforeEach
    void setUp() {
        analyzer = new SecurityLogAnalyzer();
        baseTime = LocalDateTime.of(2026, 12, 2, 12, 0, 0);
    }

    @Test
    @Timeout(2)
    void findFirstCriticalEvent_shouldShortCircuitOnInfiniteStream() {
        AtomicInteger counter = new AtomicInteger(0);
        Stream<SecurityLog> infiniteStream = Stream.generate(() -> {
            int idx = counter.incrementAndGet();
            String severity = (idx == 15) ? "CRITICAL" : "INFO";
            return new SecurityLog("10.0.0." + (idx % 255), severity, "Event #" + idx, baseTime.plusSeconds(idx));
        });

        Optional<SecurityLog> result = analyzer.findFirstCriticalEvent(infiniteStream);

        assertTrue(result.isPresent());
        SecurityLog found = result.orElseThrow();
        assertEquals("CRITICAL", found.severityLevel());
        assertEquals("Event #15", found.eventDescription());
        assertEquals(15, counter.get());
    }

    @Test
    void findFirstCriticalEvent_shouldReturnEmptyOptionalWhenNoCriticalLogsExist() {
        Stream<SecurityLog> finiteStream = Stream.of(
                new SecurityLog("192.168.1.1", "INFO", "User login", baseTime),
                new SecurityLog("192.168.1.2", "WARN", "High latency", baseTime.plusSeconds(5))
        );

        Optional<SecurityLog> result = analyzer.findFirstCriticalEvent(finiteStream);

        assertTrue(result.isEmpty());
    }

    @Test
    @Timeout(2)
    void getLogsBeforeDeadline_shouldStopConsumingInfiniteStreamAtDeadline() {
        Stream<SecurityLog> infiniteStream = Stream.iterate(0, i -> i + 1)
                .map(i -> new SecurityLog(
                        "172.16.0.1",
                        "INFO",
                        "Heartbeat " + i,
                        baseTime.plusMinutes(i)
                ));

        LocalDateTime deadline = baseTime.plusMinutes(4);

        List<SecurityLog> result = analyzer.getLogsBeforeDeadline(infiniteStream, deadline);

        assertEquals(4, result.size());
        assertEquals("Heartbeat 0", result.getFirst().eventDescription());
        assertEquals("Heartbeat 3", result.getLast().eventDescription());
    }

    @Test
    @Timeout(2)
    void getLogsBeforeDeadline_shouldReturnEmptyListIfFirstEventIsAtOrAfterDeadline() {
        Stream<SecurityLog> infiniteStream = Stream.iterate(0, i -> i + 1)
                .map(i -> new SecurityLog("10.0.0.1", "INFO", "Log " + i, baseTime.plusMinutes(i)));

        List<SecurityLog> result = analyzer.getLogsBeforeDeadline(infiniteStream, baseTime);

        assertTrue(result.isEmpty());
    }

    @Test
    @Timeout(2)
    void detectIpBursts_shouldDetectConsecutiveBurstsAndLimitReportsOnInfiniteStream() {
        // Генеруємо нескінченну послідовність пакетів:
        // 0..1: 10.0.0.1 (2 рази - не дотягує до порогу 3)
        // 2..5: 192.168.1.10 (4 рази поспіль -> 1-й burst)
        // 6:    10.0.0.2 (1 раз - перериває серію)
        // 7..9: 192.168.1.20 (3 рази поспіль -> 2-й burst, досягнуто maxIpsToReport = 2, стрім зупиняється)
        // 10+:  нескінченний хвіст, який не має опрацьовуватися
        Stream<SecurityLog> infiniteStream = Stream.iterate(0, i -> i + 1)
                .map(i -> {
                    String ip;
                    if (i < 2) {
                        ip = "10.0.0.1";
                    } else if (i < 6) {
                        ip = "192.168.1.10";
                    } else if (i == 6) {
                        ip = "10.0.0.2";
                    } else if (i < 10) {
                        ip = "192.168.1.20";
                    } else {
                        ip = "10.0.0.99";
                    }
                    return new SecurityLog(ip, "WARN", "Auth attempt #" + i, baseTime.plusSeconds(i));
                });

        List<String> burstIps = analyzer.detectIpBursts(infiniteStream, 3, 2);

        assertEquals(List.of("192.168.1.10", "192.168.1.20"), burstIps);
    }

    @Test
    void detectIpBursts_shouldDetectRepeatedBurstAfterInterruption() {
        Stream<SecurityLog> finiteStream = Stream.of(
                new SecurityLog("10.1.1.1", "WARN", "1", baseTime),
                new SecurityLog("10.1.1.1", "WARN", "2", baseTime.plusSeconds(1)),
                new SecurityLog("10.1.1.2", "INFO", "break", baseTime.plusSeconds(2)),
                new SecurityLog("10.1.1.1", "WARN", "3", baseTime.plusSeconds(3)),
                new SecurityLog("10.1.1.1", "WARN", "4", baseTime.plusSeconds(4))
        );

        List<String> burstIps = analyzer.detectIpBursts(finiteStream, 2, 5);

        assertEquals(List.of("10.1.1.1", "10.1.1.1"), burstIps);
    }

    @Test
    void methods_shouldThrowIllegalArgumentExceptionOnInvalidArguments() {
        LocalDateTime now = LocalDateTime.now();

        assertThrows(IllegalArgumentException.class, () -> analyzer.findFirstCriticalEvent(null));

        assertThrows(IllegalArgumentException.class, () -> analyzer.getLogsBeforeDeadline(null, now));
        assertThrows(IllegalArgumentException.class, () -> analyzer.getLogsBeforeDeadline(Stream.empty(), null));

        assertThrows(IllegalArgumentException.class, () -> analyzer.detectIpBursts(null, 3, 2));
        assertThrows(IllegalArgumentException.class, () -> analyzer.detectIpBursts(Stream.empty(), 0, 2));
        assertThrows(IllegalArgumentException.class, () -> analyzer.detectIpBursts(Stream.empty(), -1, 2));
        assertThrows(IllegalArgumentException.class, () -> analyzer.detectIpBursts(Stream.empty(), 3, 0));
        assertThrows(IllegalArgumentException.class, () -> analyzer.detectIpBursts(Stream.empty(), 3, -5));
    }
}

package ec.uteq.ssdc.gateway;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.LongSupplier;

final class DestinationCircuitBreaker {
    private final int failureLimit;
    private final long windowNanos;
    private final long openNanos;
    private final LongSupplier clock;
    private final Deque<Long> failures = new ArrayDeque<>();
    private long generation;
    private long reopenedAt;
    private State state = State.CLOSED;

    DestinationCircuitBreaker(GatewayProperties properties, LongSupplier clock) {
        this.failureLimit = properties.getCircuitBreakerFailures();
        this.windowNanos = Duration.ofSeconds(properties.getCircuitBreakerWindowSeconds()).toNanos();
        this.openNanos = Duration.ofSeconds(properties.getCircuitBreakerOpenSeconds()).toNanos();
        this.clock = clock;
    }

    synchronized Permit tryAcquire() {
        if (state == State.PROBING) {
            return null;
        }
        if (state == State.OPEN) {
            if (clock.getAsLong() - reopenedAt < 0) {
                return null;
            }
            state = State.PROBING;
        }
        return new Permit(generation, state == State.PROBING);
    }

    synchronized void complete(Permit permit, boolean failed) {
        // Las llamadas anteriores a una apertura no pueden cambiar su estado.
        if (permit.generation() != generation) {
            return;
        }
        long now = clock.getAsLong();
        if (permit.probe()) {
            if (failed) {
                open(now);
            } else {
                state = State.CLOSED;
                generation++;
            }
            return;
        }
        if (!failed) {
            return;
        }
        while (!failures.isEmpty() && now - failures.getFirst() >= windowNanos) {
            failures.removeFirst();
        }
        failures.addLast(now);
        if (failures.size() >= failureLimit) {
            open(now);
        }
    }

    private void open(long now) {
        state = State.OPEN;
        reopenedAt = now + openNanos;
        generation++;
        failures.clear();
    }

    record Permit(long generation, boolean probe) {}

    private enum State { CLOSED, OPEN, PROBING }
}

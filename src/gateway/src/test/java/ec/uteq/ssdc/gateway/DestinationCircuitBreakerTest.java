package ec.uteq.ssdc.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class DestinationCircuitBreakerTest {
    private final AtomicLong time = new AtomicLong();
    private final DestinationCircuitBreaker breaker = new DestinationCircuitBreaker(new GatewayProperties(), time::get);

    @Test
    void allowsOnlyOneProbeAndClosesAfterItSucceeds() {
        for (int failure = 0; failure < 5; failure++) {
            recordFailure();
        }
        assertThat(breaker.tryAcquire()).isNull();

        advance(15);
        var probe = breaker.tryAcquire();
        assertThat(probe).isNotNull();
        assertThat(probe.probe()).isTrue();
        assertThat(breaker.tryAcquire()).isNull();

        breaker.complete(probe, true);
        assertThat(breaker.tryAcquire()).isNull();
        advance(15);
        breaker.complete(breaker.tryAcquire(), false);
        assertThat(breaker.tryAcquire().probe()).isFalse();
    }

    @Test
    void ignoresFailuresOutsideTheRollingWindow() {
        for (int failure = 0; failure < 4; failure++) {
            recordFailure();
        }
        advance(31);
        recordFailure();

        assertThat(breaker.tryAcquire()).isNotNull();
    }

    private void recordFailure() {
        var permit = breaker.tryAcquire();
        assertThat(permit).isNotNull();
        breaker.complete(permit, true);
    }

    private void advance(long seconds) {
        time.addAndGet(Duration.ofSeconds(seconds).toNanos());
    }
}

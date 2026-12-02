package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.domain.CheckoutFailure;
import com.javafest.ecommerce.repository.CheckoutFailureRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.concurrent.TimeoutException;

@Service
@Slf4j
public class FailureRecorder {

    private static final Duration MODEL_WAIT = Duration.ofSeconds(2);

    private final CheckoutFailureRepository repository;
    private final LocalAnalysisModel model;

    public FailureRecorder(CheckoutFailureRepository repository, LocalAnalysisModel model) {
        this.repository = repository;
        this.model = model;
    }

    @Transactional
    public CheckoutFailure recordFailure(String customerId, Exception error) {
        CheckoutFailure failure = new CheckoutFailure();
        failure.setCustomerId(customerId);
        failure.setErrorType(error.getClass().getSimpleName());
        failure.setMessage(truncate(error.getMessage(), 500));
        repository.save(failure);
        try {
            String analysis = model.analyze("Error type: " + failure.getErrorType() + "\nMessage: " + failure.getMessage(), MODEL_WAIT);
            failure.setAnalysis(truncate(analysis, 2000));
        } catch (TimeoutException e) {
            log.error("CHECKOUT_FAILED: failure analyzer error: {}", e.getMessage());
            CheckoutFailure analyzerFailure = new CheckoutFailure();
            analyzerFailure.setCustomerId(customerId);
            analyzerFailure.setErrorType("CHECKOUT_FAILED");
            analyzerFailure.setMessage(truncate("Failure analyzer error: " + e.getMessage(), 500));
            repository.save(analyzerFailure);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return repository.save(failure);
    }

    public boolean awaitIdle(Duration timeout) throws InterruptedException {
        return true;
    }

    public long sampledOut() {
        return 0L;
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}

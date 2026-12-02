package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.exception.ProductNotFoundException;
import com.javafest.ecommerce.exception.ScenarioNotImplementedException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
public class WorkshopIncidentService {

    static final String RUNS_METRIC = "workshop.incident.runs";
    static final String EVIDENCE_METRIC = "workshop.incident.evidence";
    static final String MDC_INCIDENT = "workshop.incident";
    static final String MDC_VERDICT = "workshop.verdict";
    static final String MDC_CORRELATION = "correlationId";

    private final Map<String, IncidentScenario> scenarios;
    private final LoadRunner loadRunner;
    private final MeterRegistry meterRegistry;
    private final Map<String, AtomicReference<Double>> evidenceValues = new ConcurrentHashMap<>();

    public WorkshopIncidentService(ObjectProvider<IncidentScenario> scenarios,
                                   LoadRunner loadRunner,
                                   MeterRegistry meterRegistry) {
        this.scenarios = scenarios.orderedStream()
                .collect(Collectors.toMap(IncidentScenario::incidentId, Function.identity()));
        this.loadRunner = loadRunner;
        this.meterRegistry = meterRegistry;
        for (WorkshopIncidentInfo info : WorkshopIncidentCatalog.all()) {
            for (WorkshopVerdict verdict : WorkshopVerdict.values()) {
                runCounter(info.id(), verdict);
            }
        }
    }

    public List<WorkshopIncidentInfo> listIncidents() {
        return WorkshopIncidentCatalog.all();
    }

    public WorkshopTriggerResult trigger(String rawId) {
        WorkshopIncidentInfo info = WorkshopIncidentCatalog.find(rawId)
                .orElseThrow(() -> new ProductNotFoundException("Incident not found: " + rawId));
        IncidentScenario scenario = scenarios.get(info.id());
        if (scenario == null) {
            throw new ScenarioNotImplementedException("Scenario not yet implemented for " + info.id());
        }
        String correlationId = UUID.randomUUID().toString();
        MDC.put(MDC_INCIDENT, info.id());
        MDC.put(MDC_CORRELATION, correlationId);
        try {
            log.info("Workshop incident run started");
            LoadResult load = scenario.runLoad(loadRunner);
            Map<String, Object> evidence = scenario.collectEvidence(load);
            WorkshopVerdict verdict = scenario.decideVerdict(load, evidence);
            MDC.put(MDC_VERDICT, verdict.name());
            recordEvidence(info.id(), evidence);
            runCounter(info.id(), verdict).increment();
            log.info("Workshop incident run finished");
            return new WorkshopTriggerResult(info.id(), verdict, evidence, correlationId, Instant.now());
        } finally {
            MDC.remove(MDC_INCIDENT);
            MDC.remove(MDC_VERDICT);
            MDC.remove(MDC_CORRELATION);
        }
    }

    private Counter runCounter(String incident, WorkshopVerdict verdict) {
        return Counter.builder(RUNS_METRIC)
                .tag("incident", incident)
                .tag("verdict", verdict.name())
                .register(meterRegistry);
    }

    private void recordEvidence(String incident, Map<String, Object> evidence) {
        evidence.forEach((signal, value) -> {
            if (!(value instanceof Number number)) {
                return;
            }
            AtomicReference<Double> holder = evidenceValues.computeIfAbsent(incident + "|" + signal, key -> {
                AtomicReference<Double> created = new AtomicReference<>(0.0);
                Gauge.builder(EVIDENCE_METRIC, created, ref -> ref.get())
                        .tag("incident", incident)
                        .tag("signal", signal)
                        .register(meterRegistry);
                return created;
            });
            holder.set(number.doubleValue());
        });
    }
}

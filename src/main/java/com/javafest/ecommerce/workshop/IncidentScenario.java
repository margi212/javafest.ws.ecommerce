package com.javafest.ecommerce.workshop;

import java.util.Map;

public interface IncidentScenario {

    String incidentId();

    LoadResult runLoad(LoadRunner loadRunner);

    Map<String, Object> collectEvidence(LoadResult load);

    WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence);
}

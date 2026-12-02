package com.javafest.ecommerce.ai;

import java.util.List;

public record RunbookDocument(String source, int version, String status, String text) {

    public List<String> remediationSteps() {
        List<String> steps = new java.util.ArrayList<>();
        boolean inRemediation = false;
        for (String line : text.lines().toList()) {
            if (line.startsWith("Remediation:")) {
                inRemediation = true;
            } else if (inRemediation && line.matches("^\\d+\\.\\s.*")) {
                steps.add(line.replaceFirst("^\\d+\\.\\s*", ""));
            }
        }
        return steps;
    }
}

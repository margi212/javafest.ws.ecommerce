package com.javafest.ecommerce.ai;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
public class RunbookLibrary {

    private final List<RunbookDocument> documents;

    public RunbookLibrary() {
        this.documents = load();
    }

    public List<RunbookDocument> all() {
        return documents;
    }

    private static List<RunbookDocument> load() {
        try {
            List<RunbookDocument> loaded = new ArrayList<>();
            for (Resource resource : new PathMatchingResourcePatternResolver().getResources("classpath:ai/runbooks/*.md")) {
                String text = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                loaded.add(new RunbookDocument(resource.getFilename(),
                        Integer.parseInt(header(text, "Version")), header(text, "Status"), text));
            }
            return List.copyOf(loaded);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String header(String text, String key) {
        return text.lines()
                .filter(line -> line.startsWith(key + ":"))
                .map(line -> line.substring(key.length() + 1).trim())
                .findFirst()
                .orElse("");
    }
}

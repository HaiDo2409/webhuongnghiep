package vn.edu.huongnghiep.modules.careers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/** Versioned, explicitly estimated references; never overwrite imported career-specific salaries. */
@Service
public class SalaryReferenceService {
    private record Entry(JsonNode rule, JsonNode dataset) {}
    private final Map<String, Entry> byCode = new HashMap<>();

    public SalaryReferenceService(ObjectMapper mapper) throws IOException {
        load(mapper, "reference/vn-salary-2026-v1.json");
        load(mapper, "reference/vn-salary-app-estimates-2026-v1.json");
    }

    private void load(ObjectMapper mapper, String resource) throws IOException {
        JsonNode reference;
        try (var input = new ClassPathResource(resource).getInputStream()) { reference = mapper.readTree(input); }
        for (var rule : reference.path("rules")) {
            if (rule.path("minMillion").asInt() <= 0 || rule.path("maxMillion").asInt() < rule.path("minMillion").asInt())
                throw new IllegalStateException("Invalid salary reference range");
            for (var code : rule.path("codes")) {
                if (!code.asText().matches("\\d{2}-\\d{4}\\.\\d{2}"))
                    throw new IllegalStateException("Invalid salary reference code: " + code.asText());
                if (byCode.putIfAbsent(code.asText(), new Entry(rule, reference)) != null)
                    throw new IllegalStateException("Duplicate salary reference: " + code.asText());
            }
        }
    }

    public void supplement(ObjectNode career, String onetCode) {
        // Partial existing salary data also stays untouched; do not mix two sources.
        if (career.hasNonNull("salaryMinVnd") || career.hasNonNull("salaryMaxVnd")) return;
        var entry = byCode.get(onetCode);
        if (entry == null) return; // New codes require an explicit reference or estimate.
        var rule = entry.rule();
        var reference = entry.dataset();
        career.remove(java.util.List.of("salarySourceUrl", "salaryRetrievedAt", "salaryEstimatedAt"));
        career.put("salaryMinVnd", rule.path("minMillion").asLong() * 1_000_000L);
        career.put("salaryMaxVnd", rule.path("maxMillion").asLong() * 1_000_000L);
        career.put("salaryPeriod", "MONTH");
        career.put("salaryKind", reference.path("kind").asText("ESTIMATE"));
        career.put("salaryRegion", value(rule, reference, "region"));
        career.put("salaryYear", reference.path("year").asInt());
        career.put("salaryExperience", value(rule, reference, "experience"));
        career.put("salaryBasis", rule.path("basis").asText("GROSS"));
        career.put("salaryReferenceRole", rule.path("role").asText());
        career.put("salarySourceName", value(rule, reference, "sourceName"));
        String sourceUrl = value(rule, reference, "sourceUrl");
        if (!sourceUrl.isBlank()) career.put("salarySourceUrl", sourceUrl + (rule.has("page") ? "#page=" + rule.path("page").asInt() : ""));
        career.put("salaryMethod", value(rule, reference, "method"));
        career.put("salaryReferenceVersion", reference.path("version").asText());
        if (reference.hasNonNull("retrievedAt")) career.put("salaryRetrievedAt", reference.path("retrievedAt").asText());
        if (reference.hasNonNull("estimatedAt")) career.put("salaryEstimatedAt", reference.path("estimatedAt").asText());
    }

    private String value(JsonNode rule, JsonNode reference, String key) {
        return rule.path(key).asText(reference.path(key).asText());
    }
}

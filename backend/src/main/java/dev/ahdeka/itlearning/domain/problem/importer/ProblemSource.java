package dev.ahdeka.itlearning.domain.problem.importer;

import java.util.Map;

public record ProblemSource(
        String location,
        String metaYaml,
        Map<String, String> markdowns
) {
    // 데이터 불변용 compact constructor
    public ProblemSource {
        markdowns = Map.copyOf(markdowns);
    }
}

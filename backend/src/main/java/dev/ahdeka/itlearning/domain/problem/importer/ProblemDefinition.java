package dev.ahdeka.itlearning.domain.problem.importer;

import dev.ahdeka.itlearning.domain.problem.entity.ProblemCategory;
import dev.ahdeka.itlearning.domain.problem.entity.ProblemDifficulty;
import dev.ahdeka.itlearning.domain.problem.entity.ProblemType;

import java.util.List;
import java.util.Map;

public record ProblemDefinition(
        String location,
        String slug,
        ProblemType type,
        ProblemCategory category,
        ProblemDifficulty difficulty,
        boolean caseSensitive,
        List<Choice> choices,
        List<String> answers,
        Map<String, Translation> translations
) {
    // 데이터 불변용 compact constructor
    public ProblemDefinition {
        choices = List.copyOf(choices);
        answers = List.copyOf(answers);
        translations = Map.copyOf(translations);
    }

    public record Choice(
            String key,
            boolean correct
    ) {}

    public record Translation(
            String title,
            String body,
            String explanation,
            Map<String, String> choices
    ) {
        public Translation {
            choices = Map.copyOf(choices);
        }
    }
}

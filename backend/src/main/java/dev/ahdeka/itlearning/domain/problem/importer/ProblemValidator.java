package dev.ahdeka.itlearning.domain.problem.importer;

import dev.ahdeka.itlearning.domain.problem.entity.ProblemType;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ProblemValidator {

    private static final String REQUIRED_LOCALE = "ko";
    private static final Set<String> SUPPORTED_LOCALES = Set.of("ko", "en", "ja");

    public List<String> validate(ProblemDefinition problem) {
        List<String> errors = new ArrayList<>();

        validateMeta(problem, errors);
        validateByType(problem, errors);
        validateTranslations(problem, errors);

        return errors;
    }

    // ========== private 메서드 ==========

    private void validateMeta(ProblemDefinition problem, List<String> errors) {
        // location: linux/chmod-owner-write -> 폴더명: chmod-owner-write
        String folder = problem.location().substring(problem.location().lastIndexOf('/') + 1);

        if (!folder.equals(problem.slug())) errors.add("slug가 폴더명과 다릅니다: " + problem.slug());
        if (problem.type() == null) errors.add("type이 없습니다");
        if (problem.category() == null) errors.add("category가 없습니다");
        if (problem.difficulty() == null) errors.add("difficulty가 없습니다");
    }

    private void validateByType(ProblemDefinition problem, List<String> errors) {
        if (problem.type() == ProblemType.MULTIPLE_CHOICE) {
            long correctCount = problem.choices().stream()
                    .filter(ProblemDefinition.Choice::correct)
                    .count();

            if (problem.choices().size() < 2) errors.add("객관식은 선택지가 2개 이상이어야 합니다");
            if (correctCount != 1) errors.add("객관식은 정답이 1개여야 합니다: " + correctCount + "개 존재");
            if (!problem.answers().isEmpty()) errors.add("객관식에는 answers를 쓸 수 없습니다");
        }

        if (problem.type() == ProblemType.SHORT_ANSWER) {
            if (problem.answers().isEmpty()) errors.add("주관식은 answers가 1개 이상이어야 합니다");
            if (!problem.choices().isEmpty()) errors.add("주관식에는 choices를 쓸 수 없습니다");
        }
    }

    private void validateTranslations(ProblemDefinition problem, List<String> errors) {
        if (!problem.translations().containsKey(REQUIRED_LOCALE)) errors.add("ko.md가 없습니다");

        Set<String> choiceKeys = problem.choices().stream()
                .map(ProblemDefinition.Choice::key)
                .collect(Collectors.toSet());

        boolean hasBlankKey = choiceKeys.stream().anyMatch(key -> key == null || key.isBlank());
        if (hasBlankKey || choiceKeys.size() != problem.choices().size()) errors.add("선택지 key가 없거나 중복됩니다");

        problem.translations().forEach((locale, translation) -> {
            String file = locale + ".md: ";

            if (!SUPPORTED_LOCALES.contains(locale)) errors.add(file + "지원하지 않는 언어입니다");
            if (translation.body().isBlank()) errors.add(file + "본문이 비어 있습니다");
            if (!choiceKeys.equals(translation.choices().keySet())) errors.add(file + "선택지 key가 meta.yaml과 다릅니다");
            if (translation.explanation() == null && translation.body().contains("<!--")) errors.add(file + "해설 구분자 오타로 보입니다");
        });
    }
}

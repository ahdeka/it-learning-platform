package dev.ahdeka.itlearning.domain.problem.importer;

import dev.ahdeka.itlearning.domain.problem.entity.Problem;
import dev.ahdeka.itlearning.domain.problem.repository.ProblemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProblemImportService {

    private final ProblemLoader loader;
    private final ProblemParser parser;
    private final ProblemValidator validator;
    private final ProblemRepository problemRepository;

    @Transactional
    public void importAll() {
        List<ProblemDefinition> definitions = loadDefinitions();

        Map<String, Problem> remaining = problemRepository.findAll().stream()
                .collect(Collectors.toMap(Problem::getSlug, Function.identity()));

        for (ProblemDefinition definition : definitions) {
            Problem problem = remaining.remove(definition.slug());

            if (problem == null) {
                problemRepository.save(toEntity(definition));
            } else {
                problem.update(definition.type(), definition.category(),
                        definition.difficulty(), definition.caseSensitive());
            }
        }

        remaining.values().forEach(Problem::deactivate);
    }

    // ========== private 메서드 ==========

    private List<ProblemDefinition> loadDefinitions() {
        List<ProblemDefinition> definitions = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Set<String> slugs = new HashSet<>();

        for (ProblemSource source : loader.loadAll()) {
            try {
                ProblemDefinition definition = parser.parse(source);
                String prefix = "[" + source.location() + "] ";

                validator.validate(definition).forEach(error -> errors.add(prefix + error));
                if (!slugs.add(definition.slug())) errors.add(prefix + "slug가 다른 문제와 중복됩니다");

                definitions.add(definition);
            } catch (ProblemParseException e) {
                errors.add(e.getMessage());
            }
        }

        if (!errors.isEmpty()) {
            throw new IllegalStateException("문제 파일 오류 " + errors.size() + "건\n" + String.join("\n", errors));
        }

        return definitions;
    }

    private Problem toEntity(ProblemDefinition definition) {
        return Problem.builder()
                .slug(definition.slug())
                .type(definition.type())
                .category(definition.category())
                .difficulty(definition.difficulty())
                .caseSensitive(definition.caseSensitive())
                .build();
    }
}

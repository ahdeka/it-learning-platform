package dev.ahdeka.itlearning.domain.problem.importer;

import dev.ahdeka.itlearning.domain.problem.entity.ProblemCategory;
import dev.ahdeka.itlearning.domain.problem.entity.ProblemDifficulty;
import dev.ahdeka.itlearning.domain.problem.entity.ProblemType;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.dataformat.yaml.YAMLFactory;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class ProblemParser {

    // md 파일의 front matter(title, choices 부분)를 감싸는 구분자
    private static final String FRONT_MATTER_DELIMITER = "---";
    // 본문과 해설을 나누는 구분자
    private static final String EXPLANATION_DELIMITER = "<!-- explanation -->";

    // 중복 키나 모르는 필드가 있으면 오류로 처리
    private final YAMLMapper yamlMapper = YAMLMapper.builder(
                    YAMLFactory.builder()
                            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                            .build())
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    public ProblemDefinition parse(ProblemSource source) {
        String location = source.location();

        MetaYaml meta = parseMeta(location, source.metaYaml());

        Map<String, ProblemDefinition.Translation> translations = new HashMap<>();

        for (Map.Entry<String, String> entry : source.markdowns().entrySet()) {
            String lang = entry.getKey();
            translations.put(lang, parseTranslation(location + "/" + lang + ".md", entry.getValue()));
        }

        if (meta.answers() != null && meta.answers().stream().anyMatch(this::isBlank)) {
            throw new ProblemParseException(location, "meta.yaml: answers에 빈 항목이 있습니다");
        }

        return new ProblemDefinition(
                location,
                meta.slug(),
                meta.type(),
                meta.category(),
                meta.difficulty(),
                meta.caseSensitive() == null || meta.caseSensitive(),
                toChoices(location, meta.choices()),
                meta.answers() == null ? List.of() : meta.answers(),
                translations
        );
    }

    // ========== private 메서드 ==========

    // meta.yaml 문자열 -> MetaYaml 객체로 변환
    private MetaYaml parseMeta(String location, String yaml) {
        try {
            return yamlMapper.readValue(normalize(yaml), MetaYaml.class);
        } catch (JacksonException e) {
            throw new ProblemParseException(location,
                    "meta.yaml: " + e.getOriginalMessage(), e);
        }
    }

    // ChoiceYaml -> Choice로 변환
    private List<ProblemDefinition.Choice> toChoices(String location, List<ChoiceYaml> choices) {
        // 주관식은 choices가 없으므로 빈 리스트 return
        if (choices == null) {
            return List.of();
        }

        if (choices.stream().anyMatch(Objects::isNull)) {
            throw new ProblemParseException(location, "meta.yaml: choices에 빈 항목이 있습니다");
        }

        return choices.stream()
                .map(c -> new ProblemDefinition.Choice(c.key(), Boolean.TRUE.equals(c.correct())))
                .toList();
    }

    // md 파일 개 당 -> Translation 객체 생성
    private ProblemDefinition.Translation parseTranslation(String location, String markdown) {
        // 1. front matter / 나머지로 자르기
        Split frontMatterSplit = splitFrontMatter(location, normalize(markdown));

        // 2. front matter -> FrontMatter 객체로 변환
        FrontMatter frontMatter = parseFrontMatter(location, frontMatterSplit.before());

        // 3. 나머지를 본문 / 해설로 자르기
        Split bodySplit = splitOnce(frontMatterSplit.after(), EXPLANATION_DELIMITER);
        String body;
        String explanation;

        if (bodySplit == null) {
            body = frontMatterSplit.after().strip();
            explanation = null;
        } else {
            body = bodySplit.before().strip();
            explanation = bodySplit.after().strip();
        }

        // 4. 모아서 Translation 생성
        return new ProblemDefinition.Translation(
                frontMatter.title(),
                body,
                explanation,
                frontMatter.choices() == null ? Map.of() : frontMatter.choices()
        );
    }

    // md 파일을 front matter / 나머지 (본문+해설) 로 자름
    private Split splitFrontMatter(String location, String markdown) {
        String opening = FRONT_MATTER_DELIMITER + "\n";

        if (!markdown.startsWith(opening)) {
            throw new ProblemParseException(location, "파일이 '---' 로 시작하지 않습니다");
        }

        Split split = splitOnce(markdown.substring(opening.length()), "\n" + FRONT_MATTER_DELIMITER + "\n");

        if (split == null) {
            throw new ProblemParseException(location, "front matter를 닫는 '---' 가 없습니다");
        }

        return split;
    }

    // front matter 문자열 -> FrontMatter 객체로 변환
    private FrontMatter parseFrontMatter(String location, String yaml) {
        FrontMatter frontMatter;

        try {
            frontMatter = yamlMapper.readValue(yaml, FrontMatter.class);
        } catch (JacksonException e) {
            throw new ProblemParseException(location, "front matter: " + e.getOriginalMessage(), e);
        }

        if (frontMatter.title() == null || frontMatter.title().isBlank()) {
            throw new ProblemParseException(location, "front matter에 title이 없습니다");
        }

        if (frontMatter.choices() != null && frontMatter.choices().values().stream().anyMatch(this::isBlank)) {
            throw new ProblemParseException(location, "choices에 내용이 빈 항목이 있습니다");
        }

        return frontMatter;
    }

    // delimiter가 처음 나오는 위치에서 둘로 나눔
    private Split splitOnce(String text, String delimiter) {
        int index = text.indexOf(delimiter);

        if (index < 0) return null;

        return new Split(text.substring(0, index), text.substring(index + delimiter.length()));
    }

    // BOM 제거 + 줄바꿈 통일
    private String normalize(String text) {
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }

        return text.replace("\r\n", "\n");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // ========== 중간 record 클래스 ==========

    // 파일 내용을 그대로 받아 내는 클래스
    private record MetaYaml(
            String slug,
            ProblemType type,
            ProblemCategory category,
            ProblemDifficulty difficulty,
            Boolean caseSensitive,
            List<ChoiceYaml> choices,
            List<String> answers
    ) {
    }

    private record ChoiceYaml(String key, Boolean correct) {
    }

    private record FrontMatter(String title, Map<String, String> choices) {
    }

    private record Split(String before, String after) {
    }
}

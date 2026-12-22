package dev.ahdeka.itlearning.domain.problem.importer;

import dev.ahdeka.itlearning.domain.problem.entity.ProblemCategory;
import dev.ahdeka.itlearning.domain.problem.entity.ProblemDifficulty;
import dev.ahdeka.itlearning.domain.problem.entity.ProblemType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ProblemParser")
class ProblemParserTest {

    private static final String LOCATION = "linux/sample";
    private static final String KO_LOCATION = LOCATION + "/ko.md";

    private static final String CHOICE_META = """
            slug: sample
            type: MULTIPLE_CHOICE
            category: LINUX
            difficulty: EASY
            choices:
              - key: a
                correct: true
              - key: b
            """;

    private static final String CHOICE_KO = """
            ---
            title: 제목
            choices:
              a: "644"
              b: "755"
            ---
            본문

            <!-- explanation -->
            해설
            """;

    private static final String SHORT_ANSWER_META = """
            slug: sample
            type: SHORT_ANSWER
            category: PROGRAMMING
            difficulty: EASY
            answers:
              - "nums.length"
            """;

    private static final String SHORT_ANSWER_KO = """
            ---
            title: 제목
            ---
            본문
            """;

    // Spring 없이 직접 생성
    private final ProblemParser parser = new ProblemParser();

    @Nested
    @DisplayName("올바른 파일")
    class ValidFile {

        @Test
        @DisplayName("객관식 문제를 파싱한다")
        void multipleChoice() {
            ProblemDefinition result = parse(CHOICE_META, CHOICE_KO);

            assertThat(result.location()).isEqualTo(LOCATION);
            assertThat(result.slug()).isEqualTo("sample");
            assertThat(result.type()).isEqualTo(ProblemType.MULTIPLE_CHOICE);
            assertThat(result.category()).isEqualTo(ProblemCategory.LINUX);
            assertThat(result.difficulty()).isEqualTo(ProblemDifficulty.EASY);
            assertThat(result.answers()).isEmpty();
            // b는 correct를 생략했으므로 false
            assertThat(result.choices()).containsExactly(
                    new ProblemDefinition.Choice("a", true),
                    new ProblemDefinition.Choice("b", false));
            assertThat(result.translations()).containsOnly(
                    Map.entry("ko", new ProblemDefinition.Translation(
                            "제목", "본문", "해설", Map.of("a", "644", "b", "755"))));
        }

        @Test
        @DisplayName("주관식 문제를 파싱한다")
        void shortAnswer() {
            ProblemDefinition result = parse(SHORT_ANSWER_META, SHORT_ANSWER_KO);

            assertThat(result.type()).isEqualTo(ProblemType.SHORT_ANSWER);
            assertThat(result.answers()).containsExactly("nums.length");
            assertThat(result.choices()).isEmpty();
            assertThat(result.translations().get("ko").choices()).isEmpty();
        }

        @Test
        @DisplayName("해설이 없으면 explanation은 null이다")
        void withoutExplanation() {
            ProblemDefinition result = parse(SHORT_ANSWER_META, SHORT_ANSWER_KO);

            assertThat(result.translations().get("ko").body()).isEqualTo("본문");
            assertThat(result.translations().get("ko").explanation()).isNull();
        }

        @Test
        @DisplayName("caseSensitive를 생략하면 true, false로 적으면 false다")
        void caseSensitive() {
            assertThat(parse(SHORT_ANSWER_META, SHORT_ANSWER_KO).caseSensitive()).isTrue();
            assertThat(parse(SHORT_ANSWER_META + "caseSensitive: false\n", SHORT_ANSWER_KO).caseSensitive()).isFalse();
        }

        @Test
        @DisplayName("BOM과 Windows 줄바꿈이 있어도 결과가 같다")
        void bomAndCrlf() {
            ProblemDefinition result = parse(toWindowsText(CHOICE_META), toWindowsText(CHOICE_KO));

            assertThat(result).isEqualTo(parse(CHOICE_META, CHOICE_KO));
        }
    }

    @Nested
    @DisplayName("잘못된 파일은 위치와 함께 예외가 발생한다")
    class InvalidFile {

        @Test
        @DisplayName("ko.md의 선택지 키가 중복됨")
        void duplicateChoiceKey() {
            assertKoFails("""
                    ---
                    title: 제목
                    choices:
                      a: "644"
                      a: "755"
                    ---
                    본문
                    """, "front matter");
        }

        @Test
        @DisplayName("ko.md의 선택지 내용이 비어 있음")
        void emptyChoiceText() {
            assertKoFails("""
                    ---
                    title: 제목
                    choices:
                      a: "644"
                      b:
                    ---
                    본문
                    """, "choices");
        }

        @Test
        @DisplayName("ko.md에 title이 없음")
        void missingTitle() {
            assertKoFails("""
                    ---
                    choices:
                      a: "644"
                    ---
                    본문
                    """, "title");
        }

        @Test
        @DisplayName("ko.md가 ---로 시작하지 않음")
        void missingOpeningDelimiter() {
            assertKoFails("본문\n", "시작하지 않습니다");
        }

        @Test
        @DisplayName("ko.md에 닫는 ---가 없음")
        void missingClosingDelimiter() {
            assertKoFails("""
                    ---
                    title: 제목
                    본문
                    """, "닫는");
        }

        @Test
        @DisplayName("meta.yaml의 choices에 빈 항목이 있음")
        void emptyChoiceItem() {
            // 빈 항목은 ""로 읽혀 ChoiceYaml로 변환하지 못하므로 Jackson이 먼저 예외를 던진다
            assertMetaFails("""
                    slug: sample
                    type: MULTIPLE_CHOICE
                    choices:
                      - key: a
                      -
                    """, "ChoiceYaml");
        }

        @Test
        @DisplayName("meta.yaml의 answers에 빈 항목이 있음")
        void emptyAnswerItem() {
            assertMetaFails("""
                    slug: sample
                    type: SHORT_ANSWER
                    answers:
                      - "nums.length"
                      -
                    """, "answers");
        }

        @Test
        @DisplayName("meta.yaml에 정의되지 않은 필드가 있음")
        void unknownField() {
            assertMetaFails(CHOICE_META + "dificulty: EASY\n", "dificulty");
        }

        @Test
        @DisplayName("meta.yaml의 type이 목록에 없는 값임")
        void unknownType() {
            assertMetaFails("""
                    slug: sample
                    type: ESSAY
                    """, "ESSAY");
        }
    }

    // ========== 헬퍼 메서드 ==========

    private ProblemDefinition parse(String meta, String ko) {
        return parser.parse(new ProblemSource(LOCATION, meta, Map.of("ko", ko)));
    }

    // meta.yaml은 정상, ko.md만 잘못된 경우
    private void assertKoFails(String ko, String expectedMessage) {
        assertThatThrownBy(() -> parse(CHOICE_META, ko))
                .isInstanceOf(ProblemParseException.class)
                .hasMessageContaining(KO_LOCATION)
                .hasMessageContaining(expectedMessage);
    }

    // ko.md는 정상, meta.yaml만 잘못된 경우
    private void assertMetaFails(String meta, String expectedMessage) {
        assertThatThrownBy(() -> parse(meta, CHOICE_KO))
                .isInstanceOf(ProblemParseException.class)
                .hasMessageContaining(LOCATION)
                .hasMessageContaining("meta.yaml")
                .hasMessageContaining(expectedMessage);
    }

    private static String toWindowsText(String text) {
        return "\uFEFF" + text.replace("\n", "\r\n");
    }
}

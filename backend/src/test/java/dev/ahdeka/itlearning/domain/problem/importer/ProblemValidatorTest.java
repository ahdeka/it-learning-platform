package dev.ahdeka.itlearning.domain.problem.importer;

import dev.ahdeka.itlearning.domain.problem.entity.ProblemCategory;
import dev.ahdeka.itlearning.domain.problem.entity.ProblemDifficulty;
import dev.ahdeka.itlearning.domain.problem.entity.ProblemType;
import dev.ahdeka.itlearning.domain.problem.importer.ProblemDefinition.Choice;
import dev.ahdeka.itlearning.domain.problem.importer.ProblemDefinition.Translation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ProblemValidator")
class ProblemValidatorTest {

    private static final List<Choice> CHOICES = List.of(new Choice("a", true), new Choice("b", false));
    private static final Map<String, String> CHOICE_TEXTS = Map.of("a", "644", "b", "755");

    // Spring 없이 직접 생성
    private final ProblemValidator validator = new ProblemValidator();

    @Nested
    @DisplayName("올바른 문제는 오류가 없다")
    class ValidProblem {

        @Test
        @DisplayName("객관식")
        void multipleChoice() {
            assertNoErrors(multipleChoiceOf(CHOICES, CHOICE_TEXTS));
        }

        @Test
        @DisplayName("주관식")
        void shortAnswer() {
            assertNoErrors(shortAnswerOf(Map.of("ko", translation("본문", "해설"))));
        }

        @Test
        @DisplayName("해설이 없음")
        void withoutExplanation() {
            assertNoErrors(shortAnswerOf(Map.of("ko", translation("본문", null))));
        }

        @Test
        @DisplayName("해설이 있으면 본문에 HTML 주석을 쓸 수 있음")
        void htmlCommentInBody() {
            assertNoErrors(shortAnswerOf(Map.of("ko", translation("<!-- 주석 --> 의 역할은?", "해설"))));
        }
    }

    @Nested
    @DisplayName("meta.yaml 검증")
    class Meta {

        @Test
        @DisplayName("slug가 폴더명과 다름")
        void slugMismatch() {
            ProblemDefinition problem = new ProblemDefinition(
                    "linux/sample", "other", ProblemType.SHORT_ANSWER, ProblemCategory.LINUX, ProblemDifficulty.EASY,
                    true, List.of(), List.of("정답"), Map.of("ko", translation("본문", "해설")));

            assertErrors(problem, "slug가 폴더명과 다릅니다: other");
        }

        @Test
        @DisplayName("type, category, difficulty가 없으면 오류를 모두 모아서 반환한다")
        void missingRequiredFields() {
            ProblemDefinition problem = new ProblemDefinition(
                    "linux/sample", "sample", null, null, null,
                    true, List.of(), List.of("정답"), Map.of("ko", translation("본문", "해설")));

            assertErrors(problem, "type이 없습니다", "category가 없습니다", "difficulty가 없습니다");
        }
    }

    @Nested
    @DisplayName("객관식 검증")
    class MultipleChoice {

        @Test
        @DisplayName("선택지가 1개뿐임")
        void singleChoice() {
            assertErrors(multipleChoiceOf(List.of(new Choice("a", true)), Map.of("a", "644")),
                    "객관식은 선택지가 2개 이상이어야 합니다");
        }

        @Test
        @DisplayName("정답이 0개임")
        void noCorrectChoice() {
            assertErrors(multipleChoiceOf(List.of(new Choice("a", false), new Choice("b", false)), CHOICE_TEXTS),
                    "객관식은 정답이 1개여야 합니다: 0개 존재");
        }

        @Test
        @DisplayName("정답이 2개임")
        void twoCorrectChoices() {
            assertErrors(multipleChoiceOf(List.of(new Choice("a", true), new Choice("b", true)), CHOICE_TEXTS),
                    "객관식은 정답이 1개여야 합니다: 2개 존재");
        }

        @Test
        @DisplayName("answers가 있음")
        void withAnswers() {
            assertErrors(problemOf(ProblemType.MULTIPLE_CHOICE, CHOICES, List.of("정답"),
                            Map.of("ko", new Translation("제목", "본문", "해설", CHOICE_TEXTS))),
                    "객관식에는 answers를 쓸 수 없습니다");
        }

        @Test
        @DisplayName("선택지 key가 중복됨")
        void duplicateKey() {
            assertErrors(multipleChoiceOf(
                            List.of(new Choice("a", true), new Choice("a", false), new Choice("b", false)), CHOICE_TEXTS),
                    "선택지 key가 없거나 중복됩니다");
        }

        @Test
        @DisplayName("선택지 key가 비어 있음")
        void blankKey() {
            assertErrors(multipleChoiceOf(
                            List.of(new Choice("a", true), new Choice("", false)), Map.of("a", "644", "", "755")),
                    "선택지 key가 없거나 중복됩니다");
        }

        @Test
        @DisplayName("선택지 key가 meta.yaml과 ko.md에서 다름")
        void keyMismatch() {
            assertErrors(multipleChoiceOf(CHOICES, Map.of("a", "644", "c", "755")),
                    "ko.md: 선택지 key가 meta.yaml과 다릅니다");
        }
    }

    @Nested
    @DisplayName("주관식 검증")
    class ShortAnswer {

        @Test
        @DisplayName("answers가 없음")
        void withoutAnswers() {
            assertErrors(problemOf(ProblemType.SHORT_ANSWER, List.of(), List.of(),
                            Map.of("ko", translation("본문", "해설"))),
                    "주관식은 answers가 1개 이상이어야 합니다");
        }

        @Test
        @DisplayName("choices가 있음")
        void withChoices() {
            assertErrors(problemOf(ProblemType.SHORT_ANSWER, CHOICES, List.of("정답"),
                            Map.of("ko", new Translation("제목", "본문", "해설", CHOICE_TEXTS))),
                    "주관식에는 choices를 쓸 수 없습니다");
        }
    }

    @Nested
    @DisplayName("언어별 md 검증")
    class Translations {

        @Test
        @DisplayName("ko.md가 없음")
        void missingKorean() {
            assertErrors(shortAnswerOf(Map.of("en", translation("본문", "해설"))),
                    "ko.md가 없습니다");
        }

        @Test
        @DisplayName("언어 코드가 대문자임")
        void upperCaseLocale() {
            assertErrors(shortAnswerOf(Map.of(
                            "ko", translation("본문", "해설"),
                            "KO", translation("본문", "해설"))),
                    "KO.md: 지원하지 않는 언어입니다");
        }

        @Test
        @DisplayName("본문이 비어 있음")
        void blankBody() {
            assertErrors(shortAnswerOf(Map.of("ko", translation("", "해설"))),
                    "ko.md: 본문이 비어 있습니다");
        }

        @Test
        @DisplayName("해설 구분자에 오타가 있음")
        void explanationDelimiterTypo() {
            assertErrors(shortAnswerOf(Map.of("ko", translation("본문\n<!-- explantion -->\n해설", null))),
                    "ko.md: 해설 구분자 오타로 보입니다");
        }
    }

    // ========== 헬퍼 메서드 ==========

    private void assertNoErrors(ProblemDefinition problem) {
        assertThat(validator.validate(problem)).isEmpty();
    }

    // 의도한 오류만 나왔는지 확인 (다른 오류가 섞이면 실패)
    private void assertErrors(ProblemDefinition problem, String... expectedErrors) {
        assertThat(validator.validate(problem)).containsExactly(expectedErrors);
    }

    private static ProblemDefinition multipleChoiceOf(List<Choice> choices, Map<String, String> choiceTexts) {
        return problemOf(ProblemType.MULTIPLE_CHOICE, choices, List.of(),
                Map.of("ko", new Translation("제목", "본문", "해설", choiceTexts)));
    }

    private static ProblemDefinition shortAnswerOf(Map<String, Translation> translations) {
        return problemOf(ProblemType.SHORT_ANSWER, List.of(), List.of("정답"), translations);
    }

    private static ProblemDefinition problemOf(ProblemType type, List<Choice> choices, List<String> answers,
                                               Map<String, Translation> translations) {
        return new ProblemDefinition("linux/sample", "sample", type, ProblemCategory.LINUX, ProblemDifficulty.EASY,
                true, choices, answers, translations);
    }

    private static Translation translation(String body, String explanation) {
        return new Translation("제목", body, explanation, Map.of());
    }
}

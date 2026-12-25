package dev.ahdeka.itlearning.domain.problem.importer;

import dev.ahdeka.itlearning.TestcontainersConfiguration;
import dev.ahdeka.itlearning.domain.problem.entity.Problem;
import dev.ahdeka.itlearning.domain.problem.entity.ProblemDifficulty;
import dev.ahdeka.itlearning.domain.problem.repository.ProblemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

// 테스트에 @Transactional을 붙이지 않는다
// 붙이면 importAll()의 @Transactional을 지워도 테스트가 통과해 버린다
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@DisplayName("ProblemImportService")
class ProblemImportServiceTest {

    @Autowired
    private ProblemImportService importService;

    @Autowired
    private ProblemRepository problemRepository;

    // 파일 내용을 테스트마다 바꾸기 위해 Loader만 가짜로 교체. 나머지는 실제 객체
    @MockitoBean
    private ProblemLoader loader;

    @BeforeEach
    void setUp() {
        problemRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("파일에만 있는 문제는 새로 저장한다")
    void saveNewProblem() {
        importFiles(source("a", "EASY"), source("b", "HARD"));

        assertThat(problemRepository.findAll()).extracting(Problem::getSlug)
                .containsExactlyInAnyOrder("a", "b");
        assertThat(find("a").isActive()).isTrue();
    }

    @Test
    @DisplayName("이미 있는 문제는 새로 만들지 않고 수정한다")
    void updateExistingProblem() {
        importFiles(source("a", "EASY"));
        Long id = find("a").getId();

        importFiles(source("a", "HARD"));

        assertThat(problemRepository.count()).isEqualTo(1);
        assertThat(find("a").getId()).isEqualTo(id);
        assertThat(find("a").getDifficulty()).isEqualTo(ProblemDifficulty.HARD);
    }

    @Test
    @DisplayName("파일이 없어진 문제는 삭제하지 않고 숨긴다")
    void deactivateMissingProblem() {
        importFiles(source("a", "EASY"), source("b", "EASY"));

        importFiles(source("a", "EASY"));

        assertThat(find("a").isActive()).isTrue();
        assertThat(find("b").isActive()).isFalse();
    }

    @Test
    @DisplayName("숨긴 문제의 파일이 다시 생기면 다시 노출한다")
    void reactivateProblem() {
        importFiles(source("a", "EASY"), source("b", "EASY"));
        importFiles(source("a", "EASY"));

        importFiles(source("a", "EASY"), source("b", "EASY"));

        assertThat(find("b").isActive()).isTrue();
    }

    @Test
    @DisplayName("파일이 그대로면 다시 실행해도 UPDATE하지 않는다")
    void doNothingWhenUnchanged() {
        importFiles(source("a", "EASY"));
        Problem before = find("a");

        importFiles(source("a", "EASY"));

        assertThat(problemRepository.count()).isEqualTo(1);
        // UPDATE가 나갔다면 @UpdateTimestamp 때문에 값이 바뀐다
        assertThat(find("a").getUpdatedAt()).isEqualTo(before.getUpdatedAt());
    }

    @Test
    @DisplayName("하나라도 잘못되면 아무것도 저장하지 않고 오류를 모두 알려준다")
    void saveNothingWhenAnyFileIsInvalid() {
        assertThatThrownBy(() -> importFiles(
                source("a", "EASY"),
                source("b", "WRONG"),
                new ProblemSource("linux/c", "slug: c", Map.of())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("[linux/b]")
                .hasMessageContaining("[linux/c]");

        assertThat(problemRepository.count()).isZero();
    }

    @Test
    @DisplayName("저장 중 DB 오류가 나면 먼저 저장한 문제도 롤백한다")
    void rollbackWhenDatabaseFails() {
        // 검증은 통과하지만 DB의 slug 길이 제한(100자)을 넘는다
        String tooLongSlug = "x".repeat(101);

        assertThatThrownBy(() -> importFiles(source("a", "EASY"), source(tooLongSlug, "EASY")))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(problemRepository.count()).isZero();
    }

    // ========== 헬퍼 메서드 ==========

    private void importFiles(ProblemSource... sources) {
        given(loader.loadAll()).willReturn(List.of(sources));
        importService.importAll();
    }

    private Problem find(String slug) {
        return problemRepository.findAll().stream()
                .filter(problem -> problem.getSlug().equals(slug))
                .findFirst()
                .orElseThrow();
    }

    private static ProblemSource source(String slug, String difficulty) {
        String meta = """
                slug: %s
                type: SHORT_ANSWER
                category: LINUX
                difficulty: %s
                answers:
                  - "정답"
                """.formatted(slug, difficulty);

        String ko = """
                ---
                title: 제목
                ---
                본문
                """;

        return new ProblemSource("linux/" + slug, meta, Map.of("ko", ko));
    }
}

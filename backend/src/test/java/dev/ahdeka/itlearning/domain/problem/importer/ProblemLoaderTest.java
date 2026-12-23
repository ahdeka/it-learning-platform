package dev.ahdeka.itlearning.domain.problem.importer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// 별도의 테스트 파일이 아니라 실제 resources/problems를 읽는다
@DisplayName("ProblemLoader")
class ProblemLoaderTest {

    // Spring 없이 직접 생성
    private final ProblemLoader loader = new ProblemLoader();

    @Test
    @DisplayName("문제 폴더 하나를 ProblemSource 하나로 묶는다")
    void groupFilesByFolder() {
        List<ProblemSource> sources = loader.loadAll();

        // 문제가 늘어나도 깨지지 않도록 전체 개수는 확인하지 않는다
        assertThat(sources).extracting(ProblemSource::location)
                .doesNotHaveDuplicates()
                .contains(
                        "linux/chmod-owner-write",
                        "network/dns-default-transport",
                        "programming/java-array-loop-bound");
    }

    @Test
    @DisplayName("meta.yaml과 언어별 md 내용을 구분해서 담는다")
    void separateMetaAndMarkdown() {
        ProblemSource source = loader.loadAll().stream()
                .filter(s -> s.location().equals("linux/chmod-owner-write"))
                .findFirst()
                .orElseThrow();

        assertThat(source.metaYaml()).contains("slug: chmod-owner-write");
        // key는 확장자를 뺀 언어 코드, 한글이 깨지지 않는지도 확인
        assertThat(source.markdowns()).containsKey("ko");
        assertThat(source.markdowns().get("ko")).contains("소유자만 쓰기 가능한 파일 권한");
    }

    // load -> parse -> validate를 연결한 테스트. 새 문제 파일의 실수를 앱 실행 전에 찾는다
    @Test
    @DisplayName("실제 문제 파일은 모두 파싱과 검증을 통과한다")
    void allProblemFilesAreValid() {
        ProblemParser parser = new ProblemParser();
        ProblemValidator validator = new ProblemValidator();
        List<String> errors = new ArrayList<>();

        for (ProblemSource source : loader.loadAll()) {
            try {
                validator.validate(parser.parse(source))
                        .forEach(error -> errors.add("[" + source.location() + "] " + error));
            } catch (ProblemParseException e) {
                errors.add(e.getMessage());
            }
        }

        assertThat(errors).isEmpty();
    }
}

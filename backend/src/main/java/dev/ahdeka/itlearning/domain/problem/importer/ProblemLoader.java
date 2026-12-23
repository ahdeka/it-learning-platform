package dev.ahdeka.itlearning.domain.problem.importer;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Component
public class ProblemLoader {

    // 경로: problems/{카테고리}/{문제폴더}/{파일}
    private static final String FILE_PATTERN = "classpath:problems/*/*/*.*";
    private static final String META_FILE = "meta.yaml";
    private static final String MARKDOWN_EXTENSION = ".md";

    private final ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

    public List<ProblemSource> loadAll() {
        // key: location(ex. linux/chmod-owner-write), value: (파일명 -> 내용)
        Map<String, Map<String, String>> filesByLocation = new TreeMap<>();

        try {
            for (Resource resource : resolver.getResources(FILE_PATTERN)) {
                String[] path = resource.getURL().getPath().split("/");
                String fileName = path[path.length - 1];
                String location = path[path.length - 3] + "/" + path[path.length - 2];

                filesByLocation.computeIfAbsent(location, key -> new HashMap<>())
                        .put(fileName, resource.getContentAsString(StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("문제 파일을 읽지 못했습니다", e);
        }

        if (filesByLocation.isEmpty()) {
            throw new IllegalStateException("문제 파일이 없습니다: " + FILE_PATTERN);
        }

        return filesByLocation.entrySet().stream()
                .map(entry -> toSource(entry.getKey(), entry.getValue()))
                .toList();
    }

    // ========== private 메서드 ==========

    private ProblemSource toSource(String location, Map<String, String> files) {
        String metaYaml = files.remove(META_FILE);

        if (metaYaml == null) {
            throw new ProblemParseException(location, "meta.yaml이 없습니다");
        }

        // ko.md -> key: ko
        Map<String, String> markdowns = new HashMap<>();

        files.forEach((fileName, content) -> {
            if (!fileName.endsWith(MARKDOWN_EXTENSION)) {
                throw new ProblemParseException(location, "알 수 없는 파일입니다: " + fileName);
            }
            markdowns.put(fileName.substring(0, fileName.length() - MARKDOWN_EXTENSION.length()), content);
        });

        return new ProblemSource(location, metaYaml, markdowns);
    }

}

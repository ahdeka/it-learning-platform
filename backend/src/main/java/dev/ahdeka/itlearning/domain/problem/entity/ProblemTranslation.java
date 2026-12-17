package dev.ahdeka.itlearning.domain.problem.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "problem_translations")
public class ProblemTranslation {

    @EmbeddedId
    private ProblemTranslationId id;

    @MapsId("problemId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "problem_id", nullable = false)
    private Problem problem;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    @Builder
    public ProblemTranslation(Problem problem, String locale, String title, String body, String explanation) {
        this.id = new ProblemTranslationId(problem.getId(), locale);
        this.problem = problem;
        this.title = title;
        this.body = body;
        this.explanation = explanation;
    }
}

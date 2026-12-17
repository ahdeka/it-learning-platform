package dev.ahdeka.itlearning.domain.problem.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EqualsAndHashCode
public class ProblemTranslationId implements Serializable {

    @Column(nullable = false)
    private Long problemId;

    @Column(nullable = false, length = 10)
    private String locale;

    public ProblemTranslationId(Long problemId, String locale) {
        this.problemId = problemId;
        this.locale = locale;
    }
}

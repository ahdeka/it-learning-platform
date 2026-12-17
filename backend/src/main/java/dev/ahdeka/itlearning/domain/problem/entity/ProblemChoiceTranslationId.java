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
public class ProblemChoiceTranslationId implements Serializable {

    @Column(nullable = false)
    private Long choiceId;

    @Column(nullable = false, length = 10)
    private String locale;

    public ProblemChoiceTranslationId(Long choiceId, String locale) {
        this.choiceId = choiceId;
        this.locale = locale;
    }
}

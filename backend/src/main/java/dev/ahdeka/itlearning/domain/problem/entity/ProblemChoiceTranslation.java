package dev.ahdeka.itlearning.domain.problem.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "problem_choice_translations")
public class ProblemChoiceTranslation {

    @EmbeddedId
    private ProblemChoiceTranslationId id;

    @MapsId("choiceId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "choice_id", nullable = false)
    private ProblemChoice choice;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    public ProblemChoiceTranslation(ProblemChoice choice, String locale, String content) {
        this.id = new ProblemChoiceTranslationId(choice.getId(), locale);
        this.choice = choice;
        this.content = content;
    }
}

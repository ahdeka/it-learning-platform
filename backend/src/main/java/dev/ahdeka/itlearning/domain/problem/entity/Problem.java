package dev.ahdeka.itlearning.domain.problem.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

import static jakarta.persistence.GenerationType.IDENTITY;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "problems")
public class Problem {

    @Id
    @GeneratedValue(strategy = IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100, unique = true)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProblemType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private ProblemCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ProblemDifficulty difficulty;

    @Column(nullable = false)
    private boolean caseSensitive;

    @Column(nullable = false)
    private boolean active;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @Builder
    public Problem(String slug, ProblemType type, ProblemCategory category, ProblemDifficulty difficulty,
                   boolean caseSensitive) {
        this.slug = slug;
        this.type = type;
        this.category = category;
        this.difficulty = difficulty;
        this.caseSensitive = caseSensitive;
        this.active = true;
    }

    // ========== 비즈니스 메서드 ==========

    public void update(ProblemType type, ProblemCategory category, ProblemDifficulty difficulty, boolean caseSensitive) {
        this.type = type;
        this.category = category;
        this.difficulty = difficulty;
        this.caseSensitive = caseSensitive;
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }
}

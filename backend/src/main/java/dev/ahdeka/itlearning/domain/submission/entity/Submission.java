package dev.ahdeka.itlearning.domain.submission.entity;


import dev.ahdeka.itlearning.domain.problem.entity.*;
import dev.ahdeka.itlearning.domain.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

import static jakarta.persistence.GenerationType.IDENTITY;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "submissions")
public class Submission {

    @Id
    @GeneratedValue(strategy = IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "problem_id", nullable = false)
    private Problem problem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "choice_id")
    private ProblemChoice choice;

    @Column(length = 500)
    private String answerText;

    @Column(nullable = false)
    private boolean isCorrect;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}

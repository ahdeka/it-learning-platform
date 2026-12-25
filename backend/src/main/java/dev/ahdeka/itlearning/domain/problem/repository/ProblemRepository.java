package dev.ahdeka.itlearning.domain.problem.repository;

import dev.ahdeka.itlearning.domain.problem.entity.Problem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProblemRepository extends JpaRepository<Problem, Long> {

}

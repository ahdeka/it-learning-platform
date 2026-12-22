package dev.ahdeka.itlearning.domain.problem.importer;

public class ProblemParseException extends RuntimeException {

    private final String location;

    public ProblemParseException(String location, String message) {
        super("[" + location + "] " + message);
        this.location = location;
    }

    public ProblemParseException(String location, String message, Throwable cause) {
        super("[" + location + "] " + message, cause);
        this.location = location;
    }
}

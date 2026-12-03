/*
 * Custom checked exception for AI service failures (missing/invalid API key,
 * no internet, HTTP errors, malformed JSON). SkillManager catches it and
 * falls back to the local AiStudyAdvisor so the program keeps working.
 */
public class AIServiceException extends Exception {
    public AIServiceException(String message) {
        super(message);
    }

    public AIServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}

/*
 * Custom checked exception for invalid user input and business-rule
 * violations (empty fields, duplicate IDs, self-swap, unknown user, etc.).
 */
public class InvalidSwapException extends Exception {
    public InvalidSwapException(String message) {
        super(message);
    }
}

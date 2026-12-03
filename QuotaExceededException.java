/*
 * Custom checked exception thrown when a student tries to swap after
 * reaching their role-specific limit (UG: 3, PG: 6 swaps).
 */
public class QuotaExceededException extends Exception {
    public QuotaExceededException(String message) {
        super(message);
    }
}

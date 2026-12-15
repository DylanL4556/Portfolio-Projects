package io.github.dylanl4556.flightrouter.data;

public class DataException extends RuntimeException {

    public DataException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataException(String message) {
        super(message);
    }

    public static final class Duplicate extends DataException {
        public Duplicate(String message, Throwable cause) {
            super(message, cause);
        }
    }
}

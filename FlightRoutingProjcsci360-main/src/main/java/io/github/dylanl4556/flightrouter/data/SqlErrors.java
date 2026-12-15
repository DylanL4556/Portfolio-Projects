package io.github.dylanl4556.flightrouter.data;

import java.sql.SQLException;

final class SqlErrors {

    private static final int SQLITE_CONSTRAINT = 19;

    private SqlErrors() {
    }

    static DataException translate(String message, SQLException e) {
        return translate(message, message, e);
    }

    static DataException translate(String message, String duplicateMessage, SQLException e) {
        if (isDuplicate(e)) {
            return new DataException.Duplicate(duplicateMessage, e);
        }
        return new DataException(message + ": " + e.getMessage(), e);
    }

    private static boolean isDuplicate(SQLException e) {
        String text = String.valueOf(e.getMessage());
        return e.getErrorCode() == SQLITE_CONSTRAINT && (text.contains("UNIQUE") || text.contains("PRIMARYKEY"));
    }
}

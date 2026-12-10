package com.uniconnect.repository;

import com.uniconnect.exception.ConflictException;
import com.uniconnect.exception.DataAccessException;
import com.uniconnect.interfaces.TransactionRunner;
import com.uniconnect.interfaces.TransactionWork;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Opens SQLite connections, creates the schema on first start and runs work in transactions.
 * All repositories use the small helper methods of this class, so every statement is a
 * {@link PreparedStatement} with bound parameters.
 */
// OOP[SOLID]: SRP - this class only knows how to reach the database; the repositories know the tables
// OOP[Interfaces]: Database implements TransactionRunner so services can stay free of JDBC
public final class Database implements TransactionRunner {
    private static final Logger LOG = Logger.getLogger(Database.class.getName());
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final String url;
    // OOP[Multithreading]: each thread has its own transaction connection, so threads never share one
    private final ThreadLocal<Connection> transactionConnection = new ThreadLocal<>();

    /**
     * Opens (and if necessary creates) the database file and its schema.
     *
     * @param path file path of the SQLite database; missing parent folders are created
     */
    public Database(String path) {
        this.url = "jdbc:sqlite:" + path;
        createParentFolder(path);
        createSchema();
    }

    /**
     * Binds the parameters of a prepared statement.
     */
    @FunctionalInterface
    public interface Binder {
        /**
         * Sets the parameters.
         *
         * @param statement the statement
         * @throws SQLException on a JDBC error
         */
        void bind(PreparedStatement statement) throws SQLException;
    }

    /**
     * Converts the current row of a result set into an object.
     *
     * @param <T> the object type
     */
    @FunctionalInterface
    public interface RowMapper<T> {
        /**
         * Maps the current row.
         *
         * @param resultSet the result set positioned on a row
         * @return the object
         * @throws SQLException on a JDBC error
         */
        T map(ResultSet resultSet) throws SQLException;
    }

    /**
     * Work that needs a connection.
     *
     * @param <T> result type
     */
    @FunctionalInterface
    public interface SqlWork<T> {
        /**
         * Runs the work.
         *
         * @param connection the open connection
         * @return the result
         * @throws SQLException on a JDBC error
         */
        T apply(Connection connection) throws SQLException;
    }

    /** A binder for statements without parameters. */
    public static final Binder NO_PARAMETERS = statement -> { };

    /**
     * Tells whether the database holds no users yet (a brand-new database).
     *
     * @return {@code true} when the users table is empty
     */
    public boolean isEmpty() {
        return count("SELECT COUNT(*) FROM users", NO_PARAMETERS) == 0;
    }

    /**
     * Runs work on a connection. Inside a transaction the transaction's connection is used.
     *
     * @param work the work
     * @param <T>  result type
     * @return the result
     */
    public <T> T withConnection(SqlWork<T> work) {
        Connection shared = transactionConnection.get();
        try {
            if (shared != null) {
                return work.apply(shared);
            }
            try (Connection connection = open()) {
                return work.apply(connection);
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    // OOP[Generics]: generic exception type E lets the lambda throw a checked exception through this method
    @Override
    public <T, E extends Exception> T inTransaction(TransactionWork<T, E> work) throws E {
        if (transactionConnection.get() != null) {
            return work.run();
        }
        Connection connection = openForTransaction();
        boolean committed = false;
        // OOP[Exception Handling]: try/catch/finally - the finally block always rolls back an unfinished transaction and closes the connection
        try {
            T result = work.run();
            connection.commit();
            committed = true;
            return result;
        } catch (SQLException e) {
            throw translate(e);
        } finally {
            transactionConnection.remove();
            finish(connection, committed);
        }
    }

    /**
     * Runs a SELECT and maps every row.
     *
     * @param sql    the SQL with {@code ?} placeholders
     * @param binder sets the parameters
     * @param mapper maps one row
     * @param <T>    row type
     * @return the mapped rows, possibly empty
     */
    public <T> List<T> queryList(String sql, Binder binder, RowMapper<T> mapper) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                binder.bind(statement);
                try (ResultSet rows = statement.executeQuery()) {
                    List<T> result = new ArrayList<>();
                    while (rows.next()) {
                        result.add(mapper.map(rows));
                    }
                    return result;
                }
            }
        });
    }

    /**
     * Runs a SELECT and maps the first row.
     *
     * @param sql    the SQL with {@code ?} placeholders
     * @param binder sets the parameters
     * @param mapper maps one row
     * @param <T>    row type
     * @return the first row or empty
     */
    public <T> Optional<T> queryOne(String sql, Binder binder, RowMapper<T> mapper) {
        List<T> rows = queryList(sql, binder, mapper);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    /**
     * Runs a SELECT COUNT(*) style query.
     *
     * @param sql    the SQL returning one number in the first column
     * @param binder sets the parameters
     * @return the number, zero when there is no row
     */
    public long count(String sql, Binder binder) {
        return queryOne(sql, binder, rows -> rows.getLong(1)).orElse(0L);
    }

    /**
     * Runs an INSERT, UPDATE or DELETE.
     *
     * @param sql    the SQL with {@code ?} placeholders
     * @param binder sets the parameters
     * @return the number of changed rows
     */
    public int update(String sql, Binder binder) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                binder.bind(statement);
                return statement.executeUpdate();
            }
        });
    }

    /**
     * Runs an INSERT and returns the generated row id.
     *
     * @param sql    the INSERT with {@code ?} placeholders
     * @param binder sets the parameters
     * @return the new id
     */
    public long insert(String sql, Binder binder) {
        return withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                binder.bind(statement);
                statement.executeUpdate();
            }
            return lastInsertId(connection);
        });
    }

    /**
     * Returns the id generated by the last INSERT on a connection.
     *
     * @param connection the connection that ran the INSERT
     * @return the id
     * @throws SQLException on a JDBC error
     */
    public static long lastInsertId(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT last_insert_rowid()");
             ResultSet row = statement.executeQuery()) {
            return row.next() ? row.getLong(1) : 0L;
        }
    }

    /**
     * Tells whether a JDBC error was caused by a UNIQUE constraint.
     *
     * @param error the error
     * @return {@code true} for a UNIQUE violation
     */
    public static boolean isUniqueViolation(SQLException error) {
        String message = error.getMessage();
        return message != null && message.contains("UNIQUE constraint failed");
    }

    /**
     * Formats a timestamp for storage (ISO, always with seconds).
     *
     * @param value the timestamp
     * @return the text
     */
    public static String toText(LocalDateTime value) {
        return TIMESTAMP.format(value.truncatedTo(ChronoUnit.SECONDS));
    }

    /**
     * Formats a date for storage.
     *
     * @param value the date
     * @return the ISO text
     */
    public static String toText(LocalDate value) {
        return value.toString();
    }

    /**
     * Parses a stored timestamp.
     *
     * @param text the stored text
     * @return the timestamp
     */
    public static LocalDateTime parseTimestamp(String text) {
        return LocalDateTime.parse(text, TIMESTAMP);
    }

    private Connection open() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (PreparedStatement keys = connection.prepareStatement("PRAGMA foreign_keys=ON");
             PreparedStatement wait = connection.prepareStatement("PRAGMA busy_timeout=5000")) {
            keys.execute();
            wait.execute();
            return connection;
        } catch (SQLException e) {
            connection.close();
            throw e;
        }
    }

    private Connection openForTransaction() {
        try {
            Connection connection = open();
            connection.setAutoCommit(false);
            transactionConnection.set(connection);
            return connection;
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    private void finish(Connection connection, boolean committed) {
        try {
            if (!committed) {
                connection.rollback();
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Rollback failed", e);
        } finally {
            try {
                connection.close();
            } catch (SQLException e) {
                LOG.log(Level.WARNING, "Closing the connection failed", e);
            }
        }
    }

    private void createSchema() {
        withConnection(connection -> {
            for (String ddl : Schema.statements()) {
                try (PreparedStatement statement = connection.prepareStatement(ddl)) {
                    statement.execute();
                }
            }
            return Boolean.TRUE;
        });
    }

    private static void createParentFolder(String path) {
        Path parent = Path.of(path).toAbsolutePath().getParent();
        if (parent == null) {
            return;
        }
        try {
            Files.createDirectories(parent);
        } catch (IOException e) {
            throw new DataAccessException(e);
        }
    }

    private static RuntimeException translate(SQLException error) {
        if (isUniqueViolation(error)) {
            return new ConflictException("That value is already in use.");
        }
        return new DataAccessException(error);
    }
}

package core;

import javax.sql.rowset.CachedRowSet;
import javax.sql.rowset.RowSetProvider;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

/**
 * SINGLETON PATTERN
 * Only one DatabaseManager exists in the whole application, so there is only one database connection.
 * The constructor is private, so the only way to get it is getInstance().
 *
 * The data is stored in an SQLite file (zakat.db). Before open() is called, statements are only printed:
 * SelfTest uses it that way, so tests never touch the real data.
 */
public class DatabaseManager {

    private static DatabaseManager instance;
    private String connectionString;
    private Connection connection;     // null = not connected
    private boolean quiet;             // true while saved data is being loaded

    private DatabaseManager() {
        this.connectionString = "jdbc:sqlite:zakat.db";
        System.out.println("[DB] DatabaseManager created -> " + connectionString);
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    /** Opens zakat.db (creates it the first time). Returns false when the SQLite library is missing. */
    public boolean open() {
        try {
            connection = DriverManager.getConnection(connectionString);
            System.out.println("[DB] connected to " + new java.io.File("zakat.db").getAbsolutePath());
            return true;
        } catch (SQLException e) {
            System.out.println("[DB] NOT connected, data will not be saved: " + e.getMessage());
            return false;
        }
    }

    public boolean isOpen() { return connection != null; }

    public void setQuiet(boolean quiet) { this.quiet = quiet; }

    /** Runs a CREATE TABLE statement. */
    public void createTable(String sql) {
        if (connection == null) return;
        try (Statement s = connection.createStatement()) {
            s.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Read statement (SELECT). Returns null when the database is not open. */
    public ResultSet executeQuery(String sql) {
        if (!quiet) System.out.println("[DB] " + sql);
        if (connection == null) return null;
        try (Statement s = connection.createStatement(); ResultSet rows = s.executeQuery(sql)) {
            CachedRowSet copy = RowSetProvider.newFactory().createCachedRowSet();   // stays usable after closing
            copy.populate(rows);
            return copy;
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    /** Log line for a change made by a service. DataStore writes the change to the file. */
    public int executeUpdate(String sql) {
        if (!quiet) System.out.println("[DB] " + sql);
        return 1;
    }

    /** Write statement with ? places for the values. Runs on the database when it is open. */
    public synchronized int executeUpdate(String sql, Object... values) {
        if (!quiet) System.out.println("[DB] " + sql + " " + java.util.Arrays.toString(values));
        if (connection == null) return 1;
        try (PreparedStatement p = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) p.setObject(i + 1, values[i]);
            return p.executeUpdate();
        } catch (SQLException e) {
            System.out.println("[DB] error: " + e.getMessage());
            return 0;
        }
    }

    /** Replaces the rows of the given tables in one transaction: either everything is saved or nothing is. */
    public synchronized boolean saveTables(Map<String, List<Object[]>> tables) {
        if (connection == null) return false;
        try {
            connection.setAutoCommit(false);
            try {
                for (Map.Entry<String, List<Object[]>> table : tables.entrySet()) {
                    try (Statement s = connection.createStatement()) {
                        s.executeUpdate("DELETE FROM " + table.getKey());
                    }
                    if (table.getValue().isEmpty()) continue;
                    int columns = table.getValue().get(0).length;
                    String sql = "INSERT INTO " + table.getKey() + " VALUES (?" + ", ?".repeat(columns - 1) + ")";
                    try (PreparedStatement p = connection.prepareStatement(sql)) {
                        for (Object[] row : table.getValue()) {
                            for (int i = 0; i < columns; i++) p.setObject(i + 1, row[i]);
                            p.addBatch();
                        }
                        p.executeBatch();
                    }
                }
                connection.commit();
                return true;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            System.out.println("[DB] NOT saved: " + e.getMessage());
            return false;
        }
    }

    public String getConnectionString() {
        return connectionString;
    }
}
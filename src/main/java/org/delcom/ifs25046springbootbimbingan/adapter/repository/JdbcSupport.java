package org.delcom.ifs25046springbootbimbingan.adapter.repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Utilitas JDBC murni (tanpa ORM) bersama untuk semua repository PostgreSQL. */
final class JdbcSupport {

    @FunctionalInterface
    interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    private JdbcSupport() {
    }

    static <T> List<T> query(DataSource dataSource, String sql, RowMapper<T> mapper, Object... params) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, params);
            try (ResultSet result = statement.executeQuery()) {
                List<T> rows = new ArrayList<>();
                while (result.next()) {
                    rows.add(mapper.map(result));
                }
                return rows;
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal membaca data dari database", ex);
        }
    }

    static int update(DataSource dataSource, String sql, Object... params) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bind(statement, params);
            return statement.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan data ke database", ex);
        }
    }

    static int insert(DataSource dataSource, String sql, Object... params) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(statement, params);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("ID baru tidak dikembalikan database");
                }
                return keys.getInt(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Gagal menyimpan data ke database", ex);
        }
    }

    /** Mengonversi tipe Java ke tipe JDBC; null dikirim sebagai NULL bertipe OTHER agar dapat dipakai untuk semua kolom. */
    private static void bind(PreparedStatement statement, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            int index = i + 1;
            if (value == null) {
                statement.setNull(index, java.sql.Types.OTHER);
            } else if (value instanceof LocalDate date) {
                statement.setDate(index, Date.valueOf(date));
            } else if (value instanceof LocalDateTime dateTime) {
                statement.setTimestamp(index, Timestamp.valueOf(dateTime));
            } else if (value instanceof Enum<?> enumValue) {
                statement.setString(index, enumValue.name());
            } else {
                statement.setObject(index, value);
            }
        }
    }
}

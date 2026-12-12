package org.delcom.ifs25046springbootbimbingan.adapter.repository;

import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

/** Menguji jalur error JdbcSupport tanpa membutuhkan database sungguhan. */
class JdbcSupportTests {

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == long.class) {
            return 0L;
        }
        return 0;
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler);
    }

    @Test
    void wrapsSqlExceptionsFromBrokenDataSource() {
        DataSource broken = proxy(DataSource.class, (target, method, args) -> {
            throw new SQLException("koneksi rusak");
        });
        assertThrows(IllegalStateException.class,
                () -> JdbcSupport.query(broken, "SELECT 1", result -> 1));
        assertThrows(IllegalStateException.class,
                () -> JdbcSupport.update(broken, "UPDATE tabel SET nilai = 1"));
        assertThrows(IllegalStateException.class,
                () -> JdbcSupport.insert(broken, "INSERT INTO tabel VALUES (1)"));
    }

    @Test
    void insertFailsWhenDatabaseReturnsNoGeneratedKey() {
        ResultSet keys = proxy(ResultSet.class,
                (target, method, args) -> defaultValue(method.getReturnType()));
        PreparedStatement statement = proxy(PreparedStatement.class, (target, method, args) -> {
            if ("executeUpdate".equals(method.getName())) {
                return 1;
            }
            if ("getGeneratedKeys".equals(method.getName())) {
                return keys;
            }
            return defaultValue(method.getReturnType());
        });
        Connection connection = proxy(Connection.class, (target, method, args) -> {
            if ("prepareStatement".equals(method.getName())) {
                return statement;
            }
            return defaultValue(method.getReturnType());
        });
        DataSource dataSource = proxy(DataSource.class, (target, method, args) -> {
            if ("getConnection".equals(method.getName())) {
                return connection;
            }
            return defaultValue(method.getReturnType());
        });

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> JdbcSupport.insert(dataSource, "INSERT INTO tabel VALUES (1)"));
        assertTrue(error.getMessage().contains("ID baru"));
    }
}

package ru.mirea.accesscontrol.ui;

import ru.mirea.accesscontrol.exception.BusinessException;
import ru.mirea.accesscontrol.exception.EntityNotFoundException;

import java.sql.SQLException;

public final class MenuSupport {

    private MenuSupport() {
    }

    public static void run(SqlAction action) {
        try {
            action.run();
        } catch (BusinessException | EntityNotFoundException e) {
            System.out.println("Ошибка: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("Ошибка выполнения SQL-запроса: " + e.getMessage());
        }
    }

    @FunctionalInterface
    public interface SqlAction {
        void run() throws SQLException;
    }
}

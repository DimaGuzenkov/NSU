package com.example.piggybankpro.data.local.database.migrations;

import androidx.annotation.NonNull;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

public class Migration9to10 extends Migration {
    private final String create = "id TEXT PRIMARY KEY NOT NULL, " +
            "title TEXT NOT NULL DEFAULT 'Новая цель', " +
            "description TEXT, " +
            "target_amount REAL, " +
            "current_amount REAL NOT NULL DEFAULT 0.0, " +
            "calculated_amount REAL NOT NULL DEFAULT 0.0, " +
            "currency TEXT DEFAULT 'RUB', " +
            "target_date INTEGER, " +
            "created_at INTEGER, " +
            "updated_at INTEGER, " +
            "color INTEGER, " +
            "goal_url TEXT, " +
            "parent_id TEXT, " +
            "order_position INTEGER NOT NULL DEFAULT 0, " +
            "is_completed INTEGER DEFAULT 0, " +
            "completed_date INTEGER, " +
            "is_debt INTEGER DEFAULT 0";

    private final String insert =
            "id, " +
            "title, " +
            "description, " +
            "target_amount, " +
            "current_amount, " +
            "calculated_amount, " +
            "currency, " +
            "target_date, " +
            "created_at, " +
            "updated_at, " +
            "color, " +
            "goal_url, " +
            "COALESCE(parent_id, ''), " +
            "order_position, " +
            "is_completed, " +
            "completed_date, " +
            "is_debt ";

    public Migration9to10() {
        super(9, 10);
    }

    @Override
    public void migrate(@NonNull SupportSQLiteDatabase database) {
        try {
            // 1. Получаем количество записей в старой таблице
            long oldCount = -1;
            try (android.database.Cursor cursor = database.query("SELECT COUNT(*) FROM goals")) {
                if (cursor.moveToFirst()) {
                    oldCount = cursor.getLong(0);
                }
            }

            // 2. Создаём временную таблицу
            database.execSQL("CREATE TABLE IF NOT EXISTS goals_temp (" + create + ")");

            // 3. Копируем данные с заменой parent_id
            database.execSQL("INSERT INTO goals_temp (" +
                    "id, title, description, target_amount, current_amount, calculated_amount, " +
                    "currency, target_date, created_at, updated_at, color, goal_url, " +
                    "parent_id, order_position, is_completed, completed_date, is_debt) " +
                    "SELECT " +
                    "id, title, description, target_amount, current_amount, calculated_amount, " +
                    "currency, target_date, created_at, updated_at, color, goal_url, " +
                    "COALESCE(parent_id, ''), order_position, is_completed, completed_date, is_debt " +
                    "FROM goals");

            // 4. Проверяем, что количество строк совпадает
            long newCount = -1;
            try (android.database.Cursor cursor = database.query("SELECT COUNT(*) FROM goals_temp")) {
                if (cursor.moveToFirst()) {
                    newCount = cursor.getLong(0);
                }
            }

            if (oldCount != newCount) {
                throw new IllegalStateException("Количество записей не совпадает: было " + oldCount + ", стало " + newCount);
            }

            // 5. Если всё ок — удаляем старую таблицу и переименовываем
            database.execSQL("DROP TABLE IF EXISTS goals");
            database.execSQL("CREATE TABLE IF NOT EXISTS goals (" + create + ", " +
                    "FOREIGN KEY(parent_id) REFERENCES goals(id) ON UPDATE CASCADE ON DELETE CASCADE)");
            database.execSQL("INSERT INTO goals SELECT * FROM goals_temp");
            database.execSQL("DROP TABLE IF EXISTS goals_temp");

            // 6. Индексы
            database.execSQL("CREATE INDEX IF NOT EXISTS index_goals_parent_id ON goals (parent_id)");
            database.execSQL("CREATE INDEX IF NOT EXISTS index_goals_target_date ON goals (target_date)");
        } catch (Exception e) {
            throw new RuntimeException("Migration failed", e);
        }
    }
}

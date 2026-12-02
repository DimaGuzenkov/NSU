package com.example.piggybankpro.data.local.database.migrations;

import androidx.annotation.NonNull;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

public class Migration11to12 extends Migration {
    public Migration11to12() {
        super(13, 14);
    }

    @Override
    public void migrate(@NonNull SupportSQLiteDatabase database) {
        // 2. Проставляем типы
        // 2.1. FixedAmountGoal: target_amount не NULL, target_date NULL
//        database.execSQL("UPDATE goals SET type = 'AMOUNT' " +
//                "WHERE target_amount IS NOT NULL AND target_date IS NULL");
//
//        // 2.2. TimeLimitedGoal: target_amount не NULL, target_date не NULL
//        database.execSQL("UPDATE goals SET type = 'TIME' " +
//                "WHERE target_amount IS NOT NULL AND target_date IS NOT NULL");
//
//        // 2.3. DirectoryGoal: target_amount NULL, target_date NULL, и есть дети (существуют цели с parent_id = this.id)
//        // Исключаем корневую запись (id='') – её сделаем DIRECTORY позже отдельно
        database.execSQL("UPDATE goals SET type = 'DIRECTORY' " +
                "WHERE EXISTS (SELECT 1 FROM goals AS children WHERE children.parent_id = goals.id)");

        // 2.4. LeafGoal: всё остальное (target_amount NULL, target_date NULL, нет детей) – уже 'LEAF' по умолчанию

        // 2.5. Корневая запись (id='') – сделаем её DIRECTORY, если она существует
//        database.execSQL("UPDATE goals SET type = 'DIRECTORY' WHERE id = ''");

        // 3. Пересчитываем calculated_amount для всех целей (чтобы учесть новые типы)
        // Используем те же формулы, что и в GoalDao
        // Сначала обновляем для каждой цели (кроме корня)
//        database.execSQL("UPDATE goals SET calculated_amount = " +
//                "COALESCE(current_amount, 0) + " +
//                "COALESCE((SELECT SUM(calculated_amount) FROM goals AS children WHERE children.parent_id = goals.id AND children.is_debt = 0), 0) " +
//                "WHERE id != ''");
//
//        // Затем обновляем корневую
//        database.execSQL("UPDATE goals SET calculated_amount = " +
//                "COALESCE(current_amount, 0) + " +
//                "COALESCE((SELECT SUM(calculated_amount) FROM goals AS children WHERE children.parent_id = '' AND children.is_debt = 0), 0) - " +
//                "COALESCE((SELECT SUM(target_amount - current_amount) FROM goals AS children WHERE children.parent_id = '' AND children.is_debt = 1), 0) " +
//                "WHERE id = ''");
    }
}
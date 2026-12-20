package com.fitforge.workout;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;

/**
 * Repairs legacy PostgreSQL workout/cardio/diet/weight schemas on startup:
 * 1. Drops NOT NULL constraints on legacy columns not required by current JPA entities.
 * 2. Drops restrictive legacy UNIQUE constraints/indexes that reject repeated day entries
 *    (keeping only the intentional per-user keys listed in KEEP_UNIQUE_COLUMN_SETS).
 * 3. Synchronizes pg_get_serial_sequence('<table>', 'id') to COALESCE(MAX(id), 0) + 1.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 1)
public class WorkoutSchemaRepairRunner implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(WorkoutSchemaRepairRunner.class);

    private static final List<String> TABLES = List.of(
            "workouts",
            "workout_sessions",
            "workout_exercises",
            "workout_sets",
            "exercises",
            "user_exercises",
            "workout_plans",
            "plan_exercises",
            "custom_workout_exercises",
            "workout_routines",
            "workout_sections",
            "workout_section_exercises",
            "exercise_goals",
            "push_up_logs",
            "exercise_library", "exercise_favorites",
            "cardio_sessions", "cardio_goals", "cardio_custom_exercises",
            "food_diary_entries", "meal_entries", "favorite_meals", "indian_food_items",
            "fat_loss_missions", "hydration_fiber_logs", "nutrition_grocery_lists",
            "nutrition_reminder_prefs", "nutrition_targets", "daily_calorie_balances",
            "mission_deadline_changes", "weight_entries", "physique_check_ins",
            "daily_check_ins", "meal_categories",
            "daily_tracking_days", "creatine_logs", "tracking_targets", "daily_intake",
            "autopilot_days", "autopilot_settings", "autopilot_proposals",
            "autopilot_live_workout_state", "autopilot_physique_goals", "users"
    );

    /** Unique column sets the current entities rely on; every other UNIQUE is legacy and restrictive. */
    private static final Map<String, Set<String>> KEEP_UNIQUE_COLUMN_SETS = Map.ofEntries(
            Map.entry("users", Set.of("email")),
            Map.entry("exercise_library", Set.of("name")),
            Map.entry("cardio_sessions", Set.of("external_activity_id,source,user_email")),
            Map.entry("cardio_goals", Set.of("goal_name,user_email")),
            Map.entry("autopilot_days", Set.of("plan_date,user_email")),
            Map.entry("nutrition_targets", Set.of("user_id")),
            Map.entry("nutrition_reminder_prefs", Set.of("user_id")),
            Map.entry("tracking_targets", Set.of("user_id")),
            Map.entry("fat_loss_missions", Set.of("user_id")),
            Map.entry("daily_calorie_balances", Set.of("entry_date,user_id")),
            Map.entry("nutrition_grocery_lists", Set.of("week_start_date,user_id")),
            Map.entry("favorite_meals", Set.of("name,user_email")),
            Map.entry("meal_categories", Set.of("name,user_id")),
            Map.entry("daily_check_ins", Set.of("checkin_date,user_email")),
            Map.entry("hydration_fiber_logs", Set.of("log_date,user_id")),
            Map.entry("daily_tracking_days", Set.of("tracking_date,user_id")),
            Map.entry("creatine_logs", Set.of("log_date,user_id")),
            Map.entry("exercise_goals", Set.of("exercise_name,user_email")),
            Map.entry("weight_entries", Set.of("entry_date,user_email")),
            Map.entry("weekly_plan_days", Set.of("day_of_week,user_email"))
    );

    /**
     * Only columns every current entity writes are protected here. Legacy {@code user_id} columns were
     * kept NOT NULL before, which made writes fail on tables whose entities now own rows by
     * {@code user_email} (e.g. {@code workout_sessions.user_id} stayed null -> 409 on every workout).
     * Tables whose entities really do write {@code user_id} list it in {@link #REQUIRED_ENTITY_COLUMNS}.
     */
    private static final Set<String> ALWAYS_KEEP_NOT_NULL = Set.of("id", "user_email");

    private static final Map<String, Set<String>> REQUIRED_ENTITY_COLUMNS = Map.ofEntries(
            Map.entry("workout_sessions", Set.of("id", "user_email", "name", "session_date")),
            Map.entry("workout_sets", Set.of("id", "user_email", "session_id", "exercise_name", "set_number", "reps", "weight_kg", "rest_seconds", "workout_date")),
            Map.entry("custom_workout_exercises", Set.of("id", "user_email", "name", "muscle_group", "is_deleted")),
            Map.entry("workout_routines", Set.of("id", "user_email", "name", "home_workout", "is_deleted")),
            Map.entry("workout_sections", Set.of("id", "user_email", "name")),
            Map.entry("workout_section_exercises", Set.of("id", "section_id", "exercise_name")),
            Map.entry("exercise_goals", Set.of("id", "user_email", "exercise_name", "target_weight_kg", "target_reps", "deadline_date", "is_deleted")),
            Map.entry("push_up_logs", Set.of("id", "user_email", "repetitions", "duration_seconds", "performed_at")),
            Map.entry("exercise_library", Set.of("id", "name", "muscle_group"))
            ,Map.entry("cardio_sessions", Set.of("id", "user_email", "activity", "distance_km", "duration_minutes", "pace_min_per_km", "session_date", "calories_burned", "calories_estimated", "stamina_score", "notes", "source", "external_activity_id", "average_heart_rate", "maximum_heart_rate", "elevation_gain_m", "cadence", "route_polyline", "lap_splits_json"))
            ,Map.entry("cardio_goals", Set.of("id", "user_email", "goal_name", "target_distance_km", "target_pace_min_km", "target_time_seconds", "deadline_date", "original_deadline", "revised_deadline", "is_deleted"))
            ,Map.entry("cardio_custom_exercises", Set.of("id", "user_email", "name", "category", "tracking_mode", "intensity", "met_value", "target_muscles", "notes", "low_impact", "is_deleted"))
            ,Map.entry("food_diary_entries", Set.of("id", "user_id", "entry_date", "logged_at", "meal_category", "food_name", "quantity", "unit", "preparation_type", "calories", "protein_g", "carbs_g", "fat_g", "fiber_g", "scan_confidence", "micros_json"))
            ,Map.entry("meal_entries", Set.of("id", "user_email", "name", "calories", "protein_g", "carbs_g", "fat_g", "fiber_g", "meal_type", "meal_date"))
            ,Map.entry("favorite_meals", Set.of("id", "user_email", "user_id", "name", "calories", "protein_g", "carbs_g", "fat_g", "fiber_g", "meal_type", "items_json"))
            ,Map.entry("indian_food_items", Set.of("id", "user_id", "name", "calories", "protein_g", "carbs_g", "fat_g", "fiber_g", "default_unit", "preparation_type", "is_custom", "serving_grams", "micros_json"))
            ,Map.entry("fat_loss_missions", Set.of("id", "user_id", "start_weight_kg", "target_weight_kg", "start_date", "target_date", "original_deadline", "revised_deadline", "maintenance_calories", "daily_calorie_budget"))
            ,Map.entry("hydration_fiber_logs", Set.of("id", "user_id", "log_date", "water_ml", "water_goal_ml", "fiber_target_g"))
            ,Map.entry("nutrition_grocery_lists", Set.of("id", "user_id", "week_start_date", "items_json"))
            ,Map.entry("nutrition_reminder_prefs", Set.of("id", "user_id", "meal_reminder_json", "protein_reminder_json", "water_reminder_json", "weight_reminder_json", "eod_verdict_reminder_json"))
            ,Map.entry("nutrition_targets", Set.of("id", "user_id", "calories", "protein_g", "carbs_g", "fat_g", "fiber_g", "water_ml", "sodium_mg_max", "sugar_g_max", "micros_json"))
            ,Map.entry("daily_calorie_balances", Set.of("id", "user_id", "entry_date", "estimated_tdee", "consumed_calories", "planned_deficit", "actual_deficit", "pending_gap_kcal"))
            ,Map.entry("mission_deadline_changes", Set.of("id", "user_id", "original_deadline", "revised_deadline", "changed_at", "notification", "daily_deficit_target", "weekly_deficit_target"))
            ,Map.entry("weight_entries", Set.of("id", "user_email", "entry_date", "weight_kg"))
            ,Map.entry("physique_check_ins", Set.of("id", "user_email", "checkin_date", "weight_kg", "waist_cm", "photo_url", "notes"))
            ,Map.entry("daily_check_ins", Set.of("id", "user_email", "checkin_date", "creatine_taken", "water_goal_met", "water_glasses", "workout_completed"))
            ,Map.entry("daily_tracking_days", Set.of("id", "user_id", "tracking_date", "water_ml", "manual_protein_g", "water_target_ml", "protein_target_g", "creatine_target_g"))
            ,Map.entry("creatine_logs", Set.of("id", "user_id", "log_date", "taken", "dose_g"))
            ,Map.entry("tracking_targets", Set.of("id", "user_id", "water_target_ml", "protein_target_g", "creatine_target_g", "updated_at"))
            ,Map.entry("autopilot_days", Set.of("id", "user_email", "plan_date", "plan_json", "manual_overrides_json", "state_json", "last_adjusted_at"))
            ,Map.entry("autopilot_settings", Set.of("id", "user_email", "auto_plan_enabled", "briefing_time", "defaults_json", "updated_at"))
            ,Map.entry("autopilot_proposals", Set.of("id", "user_email", "type", "status", "proposal_json", "created_at"))
            ,Map.entry("autopilot_live_workout_state", Set.of("id", "user_email", "workout_session_id", "exercise_name", "exercise_index", "rest_until", "updated_at"))
            ,Map.entry("autopilot_physique_goals", Set.of("id", "user_email", "focus", "goal", "measurement", "baseline", "target", "linked_exercises", "next_steps", "active", "created_at"))
    );

    private final JdbcTemplate jdbc;
    private final DataSource dataSource;
    private final TransactionTemplate transaction;

    public WorkoutSchemaRepairRunner(
            JdbcTemplate jdbc,
            DataSource dataSource,
            PlatformTransactionManager transactionManager) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!isPostgreSql()) return;
        for (String table : tablesForRepair()) {
            try {
                if (table == null || !table.matches("[a-zA-Z_][a-zA-Z0-9_]*")) continue;
                if (!tableExists(table)) continue;
                dropLegacyNotNullConstraints(table);
                transaction.executeWithoutResult(status -> {
                    dropRestrictiveUniqueConstraints(table);
                    synchronizeSequence(table);
                });
            } catch (Exception ex) {
                LOG.warn("Could not complete schema repair for table {}", table, ex);
            }
        }
    }

    /** Include newly added cardio/diet/weight/workout tables without hard-coding every future entity. */
    private List<String> tablesForRepair() {
        LinkedHashSet<String> tables = new LinkedHashSet<>(TABLES);
        try {
            tables.addAll(jdbc.queryForList(
                    "SELECT table_name FROM information_schema.tables " +
                            "WHERE table_schema = current_schema() AND table_type = 'BASE TABLE' AND " +
                            "(table_name LIKE 'cardio!_%' ESCAPE '!' OR table_name LIKE 'diet!_%' ESCAPE '!' " +
                            "OR table_name LIKE 'weight!_%' ESCAPE '!' OR table_name LIKE 'workout!_%' ESCAPE '!' " +
                            "OR table_name LIKE 'exercise!_%' ESCAPE '!' OR table_name LIKE 'daily!_intake%' ESCAPE '!' " +
                            "OR table_name LIKE 'section!_%' ESCAPE '!' OR table_name LIKE 'nutrition!_%' ESCAPE '!')",
                    String.class));
        } catch (Exception ex) {
            LOG.warn("Could not enumerate feature tables for schema repair", ex);
        }
        return List.copyOf(tables);
    }

    private boolean isPostgreSql() {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();
            return metadata != null && "PostgreSQL".equalsIgnoreCase(metadata.getDatabaseProductName());
        } catch (Exception ex) {
            LOG.warn("Could not determine database product; skipping workout schema repair", ex);
            return false;
        }
    }

    private boolean tableExists(String table) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = current_schema() AND table_name = ?",
                Integer.class,
                table);
        return count != null && count > 0;
    }

    private void dropLegacyNotNullConstraints(String table) {
        List<String> notNullColumns = jdbc.queryForList(
                "SELECT column_name FROM information_schema.columns " +
                        "WHERE table_schema = current_schema() AND table_name = ? AND is_nullable = 'NO'",
                String.class,
                table);

        Set<String> keep = REQUIRED_ENTITY_COLUMNS.getOrDefault(table, ALWAYS_KEEP_NOT_NULL);
        for (String column : notNullColumns) {
            if (column == null || ALWAYS_KEEP_NOT_NULL.contains(column) || keep.contains(column)) continue;
            // Only safe identifier characters from information_schema.
            if (!column.matches("[a-zA-Z_][a-zA-Z0-9_]*")) continue;
            try {
                jdbc.execute("ALTER TABLE \"" + table + "\" ALTER COLUMN \"" + column + "\" DROP NOT NULL");
                LOG.info("Dropped legacy NOT NULL constraint on {}.{}", table, column);
            } catch (Exception ex) {
                LOG.warn("Could not drop NOT NULL on {}.{}: {}", table, column, ex.getMessage());
            }
        }
    }

    /**
     * Legacy schemas carry UNIQUE constraints such as one row per user/exercise/date, which made a
     * second meal or set of the day fail with 409. Every unique key that is not an intentional key of
     * the current entities is removed; unnamed unique indexes created outside a constraint are dropped too.
     */
    private void dropRestrictiveUniqueConstraints(String table) {
        Set<String> keep = KEEP_UNIQUE_COLUMN_SETS.getOrDefault(table, Set.of());
        // indkey is an int2vector of attribute numbers, subscripted here so expression indexes (attnum 0) are skipped.
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT ic.relname AS index_name, " +
                        "(SELECT string_agg(a.attname, ',' ORDER BY a.attname) " +
                        "   FROM generate_series(0, i.indnatts - 1) AS s(ord) " +
                        "   JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = i.indkey[s.ord]) AS cols " +
                        "FROM pg_index i " +
                        "JOIN pg_class t ON t.oid = i.indrelid " +
                        "JOIN pg_class ic ON ic.oid = i.indexrelid " +
                        "JOIN pg_namespace n ON n.oid = t.relnamespace " +
                        "WHERE i.indisunique AND NOT i.indisprimary AND n.nspname = current_schema() AND t.relname = ?",
                table);
        for (Map<String, Object> row : rows) {
            String name = String.valueOf(row.get("index_name"));
            Object rawColumns = row.get("cols");
            if (rawColumns == null) continue;
            String columns = String.valueOf(rawColumns);
            if (keep.contains(columns) || !name.matches("[a-zA-Z_][a-zA-Z0-9_]*")) continue;
            try {
                jdbc.execute("ALTER TABLE \"" + table + "\" DROP CONSTRAINT \"" + name + "\"");
                LOG.info("Dropped restrictive UNIQUE constraint {} on {} ({})", name, table, columns);
            } catch (Exception constraintFailure) {
                try {
                    jdbc.execute("DROP INDEX IF EXISTS \"" + name + "\"");
                    LOG.info("Dropped restrictive UNIQUE index {} on {} ({})", name, table, columns);
                } catch (Exception indexFailure) {
                    LOG.warn("Could not drop UNIQUE {} on {}: {}", name, table, indexFailure.getMessage());
                }
            }
        }
    }

    private void synchronizeSequence(String table) {
        String sequence = jdbc.queryForObject(
                "SELECT pg_get_serial_sequence(?, 'id')", String.class, table);
        if (sequence == null || sequence.isBlank()) return;

        jdbc.execute("LOCK TABLE \"" + table + "\" IN ACCESS EXCLUSIVE MODE");
        Long nextId = jdbc.queryForObject(
                "SELECT COALESCE(MAX(id), 0) + 1 FROM \"" + table + "\"", Long.class);
        jdbc.queryForObject("SELECT setval(CAST(? AS regclass), ?, false)", Long.class, sequence, nextId);
        LOG.info("Synchronized PostgreSQL sequence for {} -> next id {}", table, nextId);
    }
}

package com.uniconnect.repository;

import java.util.ArrayList;
import java.util.List;

/**
 * The database schema as one embedded SQL text. Every statement ends with a semicolon.
 */
public final class Schema {
    /** All DDL statements of the application. */
    public static final String SQL = """
            CREATE TABLE IF NOT EXISTS departments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                code TEXT NOT NULL UNIQUE,
                name TEXT NOT NULL
            );

            CREATE TABLE IF NOT EXISTS courses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                department_id INTEGER NOT NULL REFERENCES departments(id) ON DELETE CASCADE,
                code TEXT NOT NULL UNIQUE,
                title TEXT NOT NULL,
                credit_hours INTEGER NOT NULL CHECK (credit_hours BETWEEN 1 AND 6)
            );

            CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                role TEXT NOT NULL CHECK (role IN ('STUDENT', 'TEACHER', 'ADMIN')),
                name TEXT NOT NULL,
                email TEXT NOT NULL UNIQUE,
                password_hash TEXT NOT NULL,
                active INTEGER NOT NULL DEFAULT 1,
                student_id TEXT,
                department_code TEXT,
                semester INTEGER,
                employee_id TEXT,
                designation TEXT,
                office TEXT,
                bio TEXT,
                head_of_department INTEGER NOT NULL DEFAULT 0
            );

            CREATE TABLE IF NOT EXISTS time_slots (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                teacher_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                slot_date TEXT NOT NULL,
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL,
                status TEXT NOT NULL CHECK (status IN ('AVAILABLE', 'BOOKED', 'BLOCKED'))
            );

            CREATE INDEX IF NOT EXISTS idx_slots_teacher_date ON time_slots(teacher_id, slot_date);

            CREATE TABLE IF NOT EXISTS schedules (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                teacher_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                day_of_week TEXT NOT NULL,
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL,
                course_code TEXT NOT NULL,
                room TEXT NOT NULL
            );

            CREATE TABLE IF NOT EXISTS appointments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL REFERENCES users(id),
                teacher_id INTEGER NOT NULL REFERENCES users(id),
                slot_id INTEGER NOT NULL REFERENCES time_slots(id) ON DELETE CASCADE,
                proposed_slot_id INTEGER REFERENCES time_slots(id) ON DELETE SET NULL,
                purpose TEXT NOT NULL,
                status TEXT NOT NULL CHECK (status IN
                    ('PENDING', 'APPROVED', 'REJECTED', 'RESCHEDULE_PROPOSED', 'CANCELLED', 'COMPLETED')),
                teacher_note TEXT,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL
            );

            CREATE UNIQUE INDEX IF NOT EXISTS uq_one_active_per_slot ON appointments(slot_id)
                WHERE status IN ('PENDING', 'APPROVED', 'RESCHEDULE_PROPOSED');

            CREATE INDEX IF NOT EXISTS idx_appointments_student ON appointments(student_id);

            CREATE INDEX IF NOT EXISTS idx_appointments_teacher ON appointments(teacher_id);

            CREATE TABLE IF NOT EXISTS message_threads (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL REFERENCES users(id),
                teacher_id INTEGER NOT NULL REFERENCES users(id),
                subject TEXT NOT NULL
            );

            CREATE TABLE IF NOT EXISTS messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                thread_id INTEGER NOT NULL REFERENCES message_threads(id) ON DELETE CASCADE,
                sender_id INTEGER NOT NULL REFERENCES users(id),
                body TEXT NOT NULL,
                sent_at TEXT NOT NULL
            );

            CREATE TABLE IF NOT EXISTS thread_unread (
                thread_id INTEGER NOT NULL REFERENCES message_threads(id) ON DELETE CASCADE,
                user_id INTEGER NOT NULL REFERENCES users(id),
                PRIMARY KEY (thread_id, user_id)
            );

            CREATE TABLE IF NOT EXISTS announcements (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                body TEXT NOT NULL,
                author_id INTEGER NOT NULL REFERENCES users(id),
                author_name TEXT NOT NULL,
                audience TEXT NOT NULL CHECK (audience IN ('ALL', 'STUDENTS', 'TEACHERS', 'DEPARTMENT')),
                department_code TEXT,
                pinned INTEGER NOT NULL DEFAULT 0,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL
            );

            CREATE TABLE IF NOT EXISTS announcement_reads (
                announcement_id INTEGER NOT NULL REFERENCES announcements(id) ON DELETE CASCADE,
                user_id INTEGER NOT NULL REFERENCES users(id),
                PRIMARY KEY (announcement_id, user_id)
            );

            CREATE TABLE IF NOT EXISTS notifications (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                recipient_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                kind TEXT NOT NULL CHECK (kind IN ('APPOINTMENT', 'ANNOUNCEMENT', 'SYSTEM')),
                title TEXT NOT NULL,
                body TEXT NOT NULL,
                is_read INTEGER NOT NULL DEFAULT 0,
                related_id INTEGER NOT NULL DEFAULT 0,
                created_at TEXT NOT NULL
            );

            CREATE INDEX IF NOT EXISTS idx_notifications_recipient ON notifications(recipient_id);
            """;

    private Schema() {
    }

    /**
     * Splits {@link #SQL} into single statements without the trailing semicolon.
     *
     * @return the statements in execution order
     */
    public static List<String> statements() {
        List<String> result = new ArrayList<>();
        for (String part : SQL.split(";")) {
            String statement = part.trim();
            if (!statement.isEmpty()) {
                result.add(statement);
            }
        }
        return result;
    }
}

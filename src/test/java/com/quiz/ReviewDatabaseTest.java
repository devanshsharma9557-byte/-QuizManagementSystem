package com.quiz;

import java.sql.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;

/** Uses a seeded demo database. All test rows belong to a rolled-back transaction. */
@EnabledIfEnvironmentVariable(named = "QUIZ_TEST_DB", matches = "true")
class ReviewDatabaseTest {
    @Test
    void fractionalAttemptReferencesStudentAndQuiz() throws SQLException {
        try (Connection db = DBConnection.getConnection()) {
            db.setAutoCommit(false);
            try (PreparedStatement insert = db.prepareStatement("""
                    INSERT INTO results (user_id, quiz_id, score, total_questions, max_marks)
                    SELECT u.id, q.id, 1.25, 1, 2.5 FROM users u CROSS JOIN quizzes q
                    WHERE u.username='student1' AND q.title='Java Basics' LIMIT 1
                    """, Statement.RETURN_GENERATED_KEYS)) {
                assertEquals(1, insert.executeUpdate(), "Import the classroom seed first");
                try (ResultSet keys = insert.getGeneratedKeys();
                     PreparedStatement read = db.prepareStatement("""
                             SELECT r.score, r.max_marks, u.role, q.title FROM results r
                             JOIN users u ON u.id=r.user_id JOIN quizzes q ON q.id=r.quiz_id
                             WHERE r.id=?
                             """)) {
                    assertTrue(keys.next());
                    read.setInt(1, keys.getInt(1));
                    try (ResultSet result = read.executeQuery()) {
                        assertTrue(result.next());
                        assertEquals(1.25, result.getDouble(1));
                        assertEquals(2.5, result.getDouble(2));
                        assertEquals("STUDENT", result.getString(3));
                        assertEquals("Java Basics", result.getString(4));
                    }
                }
            } finally {
                db.rollback();
            }
        }
    }
}

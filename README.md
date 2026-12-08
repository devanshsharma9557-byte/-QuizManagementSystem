# QuizMaster | Quiz Management System

A Java Swing desktop application for timed quizzes, with a read-only Jakarta Servlet catalogue for browsers. Students take assessments and review results. Administrators create quizzes, manage questions and inspect attempts.

## Review 2 project structure

| Location | Responsibility |
| --- | --- |
| `src/main/java/com/quiz/Main.java` | Login, registration, student dashboard, results and progress |
| `src/main/java/com/quiz/AdminDashboard.java` | Quiz settings, question authoring, student and attempt lists |
| `src/main/java/com/quiz/QuizFrame.java` | Timer, navigation, single-choice, multiple-choice and numerical grading |
| `src/main/java/com/quiz/DBConnection.java` | JDBC connection configuration shared by both interfaces |
| `src/main/java/com/quiz/web/QuizCatalogServlet.java` | Browser catalogue at `GET /quizmaster/quizzes` |
| `database/quiz_management.sql` | Fresh-install schema, demo accounts, six quizzes and 30 questions |
| `database/migrations/review1_to_review2.sql` | One-time upgrade for the repository’s original Review 1 schema |
| `src/test/java/com/quiz/ReviewDatabaseTest.java` | Integration test for fractional scores and foreign-key joins |

## Requirements and setup

Use JDK 21 or 25, Maven 3.9+, MySQL 8.x and a graphical desktop. Maven compiles to Java 21 for compatibility. Tomcat 10.1 is needed only for the browser catalogue. Run the commands from the project root.

1. Start MySQL and open its client with an account that can create or update the classroom database.

   ```sh
   mysql -u root -p
   ```

2. For a **fresh installation**, run the following inside the MySQL client.

   ```sql
   SOURCE database/quiz_management.sql;
   ```

   For an **existing installation made from the original four-table Review 1 script**, back up your database and run `SOURCE database/migrations/review1_to_review2.sql;` once. The migration keeps existing IDs and attempts, but does not add the demo accounts, quizzes or questions. After the migration completes, run the seed script too:

   ```sql
   SOURCE database/quiz_management.sql;
   ```

   The seed script creates missing tables and adds demo data without overwriting existing users or duplicating the included quizzes/questions. Do not run the one-time migration again. If your schema was customized manually, compare its columns before applying the migration.

3. Set the environment variables in the shell that launches the desktop app or Tomcat. Defaults are `jdbc:mysql://localhost:3306/quiz_management`, `root` and an empty password. The application account needs SELECT, INSERT, UPDATE and DELETE access on this classroom database. Use your own credentials.

   **Windows PowerShell**

   ```powershell
   $env:QUIZ_DB_URL = "jdbc:mysql://localhost:3306/quiz_management"
   $env:QUIZ_DB_USER = "your_mysql_user"
   $env:QUIZ_DB_PASSWORD = "your_mysql_password"
   ```

   **Linux or macOS**

   ```sh
   export QUIZ_DB_URL='jdbc:mysql://localhost:3306/quiz_management'
   export QUIZ_DB_USER='your_mysql_user'
   export QUIZ_DB_PASSWORD='your_mysql_password'
   ```

4. Build and launch the desktop application.

   ```sh
   mvn clean package
   mvn org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.mainClass=com.quiz.Main"
   ```

   The seed includes six quizzes with 30 questions, two admin accounts and seven student accounts. Numeric user IDs are assigned by MySQL and may differ between installations. Demo logins:

   | Role | Username | Password |
   | --- | --- | --- |
   | Admin | `admin` | `admin123` |
   | Admin | `quiz_admin` | `AdminQuiz2026` |
   | Student | `student1` | `demo123` |
   | Student | `student2` | `QuizDemo2026` |
   | Student | `student3` | `JavaDemo2026` |
   | Student | `student4` | `PythonDemo2026` |
   | Student | `student5` | `WebDemo2026` |
   | Student | `student6` | `DbmsDemo2026` |
   | Student | `student7` | `NetworkDemo2026` |

   The added demo accounts use salted PBKDF2 password hashes. The original `admin` and `student1` seed passwords are legacy demo values and are upgraded to PBKDF2 after their first successful login. Change all demo passwords before using outside a classroom demo. The seed can be sourced again safely: it won't overwrite existing users or duplicate the included quizzes/questions. New registrations also use PBKDF2.

5. To demonstrate the servlet, copy `target/quizmaster.war` to the `webapps` directory of Tomcat 10.1. From the configured shell start Tomcat with `bin/catalina.bat run` (Windows) or `bin/catalina.sh run` (Linux/macOS) from its installation directory. Visit <http://localhost:8080/quizmaster/quizzes>.

## Data model and design decisions

Each question belongs to one quiz. Each result belongs to one student account and one quiz. A quiz may have many questions and many attempts. The servlet reads titles, time limits and question counts for active quizzes. It omits answer keys, access codes and student information.

The attempt engine stores decimal marks and the maximum available at submission time. This preserves each new attempt’s percentage when an administrator later edits the quiz. Older attempts use the question count as the historical denominator because Review 1 did not store possible marks.

On the desktop home page the two portal cards stack below a 960-pixel width. A scroll pane keeps actions reachable in shorter windows. The timed assessment retains a question palette, review markers and countdown. The browser catalogue uses a wrapping grid and a mobile viewport. Account recovery and scheduled availability are outside the demonstrated flows.

## Reproduce the review

1. Sign in as the sample student, browse quizzes and start **Java Basics**. Select **B – extends**, submit and check the resulting percentage in My Results. The fresh seed awards 1 out of 1.
2. Resize the home window to about 700 pixels wide. Both role cards should stack. Expand it to see them side by side.
3. Open the servlet URL. The sample quiz should show a ten-minute duration and one question. Archive that quiz in Admin, then refresh the browser. The quiz should disappear. Unarchive it to restore the demo.
4. To run the JDBC integration test, set `QUIZ_TEST_DB=true` in the same shell (`$env:QUIZ_TEST_DB = "true"` in PowerShell or `export QUIZ_TEST_DB=true` in Bash), then run `mvn test`. The test inserts a fractional attempt, reads it through joins and rolls the transaction back. Maven skips this test unless explicitly enabled.

B.Tech Computer Science and Engineering, Galgotias University.

[Open the Review 2 presentation](docs/QuizMaster_Review_2.pdf)

CREATE DATABASE IF NOT EXISTS quiz_management;
USE quiz_management;

CREATE TABLE IF NOT EXISTS users (
  full_name VARCHAR(150),
  email VARCHAR(254) UNIQUE,
  mobile VARCHAR(20) UNIQUE,
  profile_picture TEXT,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(100) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role ENUM('ADMIN','STUDENT') NOT NULL DEFAULT 'STUDENT'
);
CREATE TABLE IF NOT EXISTS quizzes (
  access_code VARCHAR(255),
  requires_access_code BOOLEAN NOT NULL DEFAULT FALSE,
  is_archived BOOLEAN NOT NULL DEFAULT FALSE,
  calculator_allowed BOOLEAN NOT NULL DEFAULT FALSE,
  shuffle_questions BOOLEAN NOT NULL DEFAULT FALSE,
  shuffle_options BOOLEAN NOT NULL DEFAULT FALSE,
  id INT AUTO_INCREMENT PRIMARY KEY,
  title VARCHAR(200) NOT NULL,
  duration_minutes INT NOT NULL DEFAULT 10
);
CREATE TABLE IF NOT EXISTS questions (
  question_type ENUM('SINGLE','MULTIPLE','NUMERICAL') NOT NULL DEFAULT 'SINGLE',
  correct_options VARCHAR(32),
  correct_numeric_answer DOUBLE,
  numeric_tolerance DOUBLE NOT NULL DEFAULT 0,
  marks DECIMAL(10,2) NOT NULL DEFAULT 1,
  negative_marks DECIMAL(10,2) NOT NULL DEFAULT 0,
  id INT AUTO_INCREMENT PRIMARY KEY,
  quiz_id INT NOT NULL,
  question_text TEXT NOT NULL,
  option_a VARCHAR(500),
  option_b VARCHAR(500),
  option_c VARCHAR(500),
  option_d VARCHAR(500),
  correct_option CHAR(1),
  CONSTRAINT fk_questions_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes(id)
);
CREATE TABLE IF NOT EXISTS results (
  max_marks DECIMAL(10,2),
  id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  quiz_id INT NOT NULL,
  score DECIMAL(10,2) NOT NULL,
  total_questions INT NOT NULL,
  attempted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_results_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT fk_results_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes(id)
);

-- Demo accounts: change these passwords before using outside a classroom demo.
INSERT IGNORE INTO users (username, password_hash, role) VALUES
('admin','admin123','ADMIN'), ('student1','demo123','STUDENT');
INSERT INTO quizzes (title, duration_minutes)
SELECT 'Java Basics', 10 WHERE NOT EXISTS (SELECT 1 FROM quizzes WHERE title='Java Basics');
INSERT INTO questions (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_option)
SELECT q.id, 'Which keyword is used to inherit a class in Java?', 'implements', 'extends', 'inherits', 'instanceof', 'B'
FROM quizzes q WHERE q.title='Java Basics' AND NOT EXISTS (SELECT 1 FROM questions WHERE quiz_id=q.id);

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
INSERT IGNORE INTO users (username, password_hash, role) VALUES
('quiz_admin','PBKDF2$210000$vE13zRtQnA/5FTq4MZFATg==$j9TRIQfDK3jkm194Ft5YTYEvI7d13DeDX6+BWYmpjZ4=','ADMIN'),
('student2','PBKDF2$210000$fvZs9lscfh3awu6IhGG9Pw==$cz9LuTUD+dnHUCpfCbKt3DX/hsrTsuF/Oob/uIwLGKk=','STUDENT'),
('student3','PBKDF2$210000$UaAJczOE+wMm8LgsClbhRw==$MDdUk3VNmJTJTwaQmWa56ZdbksENPR3hjutvNR/5hYE=','STUDENT'),
('student4','PBKDF2$210000$Z1kFKqdt3petQLJWX6k0dw==$yPQtEeeAzypCRKKEOv3IsvOUKg7phkiiSZreYvNAfvA=','STUDENT'),
('student5','PBKDF2$210000$JXhAcn+wlf+wNsvYF79n7g==$T+i1p8A4TmVg8geomJLCm+REN/P5zqY7cYR2Zp9nl1k=','STUDENT'),
('student6','PBKDF2$210000$XK9xHtnmOltbhNPyQMH5Ag==$8KWka2uAJCagifo5gRf6ze4A2sgOfKL18DGWxPGnSOI=','STUDENT'),
('student7','PBKDF2$210000$zxu+1Xmo97+4ItRR2lyg/Q==$Mx05sKOp3BXBNE/zc6IGN7tesKdW0RvL9HM5ZADXY5A=','STUDENT');

INSERT INTO quizzes (title, duration_minutes)
SELECT seed.title, seed.duration_minutes
FROM (
  SELECT 'Java Basics' AS title, 10 AS duration_minutes
  UNION ALL SELECT 'Python Fundamentals', 15
  UNION ALL SELECT 'SQL Essentials', 15
  UNION ALL SELECT 'Database Concepts', 15
  UNION ALL SELECT 'Web Development Basics', 15
  UNION ALL SELECT 'Computer Networks', 15
) AS seed
WHERE NOT EXISTS (SELECT 1 FROM quizzes q WHERE q.title = seed.title);

INSERT INTO questions
  (quiz_id, question_text, option_a, option_b, option_c, option_d, correct_option)
SELECT q.id, seed.question_text, seed.option_a, seed.option_b, seed.option_c, seed.option_d, seed.correct_option
FROM (
  SELECT 'Java Basics' AS quiz_title, 'Which keyword is used to inherit a class in Java?' AS question_text, 'implements' AS option_a, 'extends' AS option_b, 'inherits' AS option_c, 'instanceof' AS option_d, 'B' AS correct_option
  UNION ALL SELECT 'Java Basics', 'Which method is the usual entry point of a Java application?', 'start()', 'main()', 'run()', 'init()', 'B'
  UNION ALL SELECT 'Java Basics', 'Which type stores a true or false value?', 'int', 'String', 'boolean', 'char', 'C'
  UNION ALL SELECT 'Java Basics', 'Which collection does not allow duplicate elements?', 'ArrayList', 'HashSet', 'LinkedList', 'Vector', 'B'
  UNION ALL SELECT 'Java Basics', 'Which keyword creates an object in Java?', 'class', 'this', 'new', 'void', 'C'
  UNION ALL SELECT 'Python Fundamentals', 'Which symbol starts a single-line comment in Python?', '//', '#', '--', '/*', 'B'
  UNION ALL SELECT 'Python Fundamentals', 'Which built-in function displays text in the console?', 'echo()', 'write()', 'print()', 'show()', 'C'
  UNION ALL SELECT 'Python Fundamentals', 'Which data type stores an ordered, changeable collection?', 'tuple', 'list', 'set', 'frozenset', 'B'
  UNION ALL SELECT 'Python Fundamentals', 'What is the result of len("quiz")?', '3', '4', '5', 'Error', 'B'
  UNION ALL SELECT 'Python Fundamentals', 'Which keyword defines a function?', 'func', 'define', 'def', 'function', 'C'
  UNION ALL SELECT 'SQL Essentials', 'Which SQL statement reads rows from a table?', 'GET', 'SELECT', 'OPEN', 'FETCH ALL', 'B'
  UNION ALL SELECT 'SQL Essentials', 'Which clause filters rows before grouping?', 'ORDER BY', 'HAVING', 'WHERE', 'LIMIT', 'C'
  UNION ALL SELECT 'SQL Essentials', 'Which keyword removes duplicate rows from query results?', 'UNIQUE', 'DISTINCT', 'SINGLE', 'ONLY', 'B'
  UNION ALL SELECT 'SQL Essentials', 'Which command adds a new row to a table?', 'UPDATE', 'INSERT', 'ALTER', 'APPEND', 'B'
  UNION ALL SELECT 'SQL Essentials', 'Which clause sorts query results?', 'SORT', 'ORDER BY', 'GROUP BY', 'ARRANGE', 'B'
  UNION ALL SELECT 'Database Concepts', 'What does a primary key identify?', 'A database server', 'A row uniquely', 'A table column type', 'A backup copy', 'B'
  UNION ALL SELECT 'Database Concepts', 'What does a foreign key usually reference?', 'A row in another or the same table', 'A database password', 'A file on disk', 'A query result only', 'A'
  UNION ALL SELECT 'Database Concepts', 'Which ACID property means a transaction is all-or-nothing?', 'Consistency', 'Isolation', 'Atomicity', 'Durability', 'C'
  UNION ALL SELECT 'Database Concepts', 'Which normal form removes repeating groups from rows?', 'First Normal Form', 'Second Normal Form', 'Third Normal Form', 'Boyce-Codd Normal Form', 'A'
  UNION ALL SELECT 'Database Concepts', 'What is an index primarily used for?', 'Speeding up data lookup', 'Encrypting every row', 'Replacing a primary key', 'Deleting duplicate tables', 'A'
  UNION ALL SELECT 'Web Development Basics', 'Which language gives a web page its structure?', 'CSS', 'HTML', 'SQL', 'XML Schema', 'B'
  UNION ALL SELECT 'Web Development Basics', 'Which language is commonly used to style web pages?', 'HTML', 'JavaScript', 'CSS', 'JSON', 'C'
  UNION ALL SELECT 'Web Development Basics', 'Which HTML element creates a hyperlink?', '<img>', '<a>', '<p>', '<div>', 'B'
  UNION ALL SELECT 'Web Development Basics', 'Which HTTP method is commonly used to retrieve a resource?', 'POST', 'DELETE', 'GET', 'PATCH', 'C'
  UNION ALL SELECT 'Web Development Basics', 'What does DOM stand for?', 'Data Object Model', 'Document Object Model', 'Digital Ordinance Map', 'Display Output Mode', 'B'
  UNION ALL SELECT 'Computer Networks', 'What does IP stand for in networking?', 'Internet Process', 'Internal Protocol', 'Internet Protocol', 'Integrated Port', 'C'
  UNION ALL SELECT 'Computer Networks', 'Which device forwards packets between networks?', 'Switch', 'Router', 'Repeater', 'Hub', 'B'
  UNION ALL SELECT 'Computer Networks', 'Which protocol is commonly used for secure web browsing?', 'FTP', 'HTTP', 'HTTPS', 'Telnet', 'C'
  UNION ALL SELECT 'Computer Networks', 'How many layers are in the OSI model?', '4', '5', '7', '8', 'C'
  UNION ALL SELECT 'Computer Networks', 'Which service translates domain names to IP addresses?', 'DHCP', 'DNS', 'SMTP', 'NTP', 'B'
) AS seed
JOIN quizzes q ON q.title = seed.quiz_title
LEFT JOIN questions existing
  ON existing.quiz_id = q.id AND existing.question_text = seed.question_text
WHERE existing.id IS NULL;

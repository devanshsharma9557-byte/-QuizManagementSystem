package com.quiz;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AdminDashboard extends JFrame {

    private static final Color NAVY = new Color(24, 39, 75);
    private static final Color BLUE = new Color(55, 100, 220);
    private static final Color GREEN = new Color(35, 155, 100);
    private static final Color RED = new Color(190, 55, 55);
    private static final Color BG = new Color(245, 247, 252);
    private static final Color WHITE = Color.WHITE;
    private static final Color TEXT = new Color(35, 45, 65);
    private static final Color BORDER = new Color(225, 230, 240);

    private final String adminUsername;

    private JTabbedPane tabs;

    private JTable quizTable;
    private JTable questionTable;
    private JTable studentTable;
    private JTable resultTable;

    private JLabel totalQuizzesLabel;
    private JLabel totalStudentsLabel;
    private JLabel totalAttemptsLabel;

    private int selectedQuizId = -1;

    public AdminDashboard(String username) {
        adminUsername = username;

        setTitle("QuizMaster | Admin Dashboard");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1200, 780);
        setMinimumSize(new Dimension(950, 650));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);

        buildInterface();
        refreshAll();

        setVisible(true);
    }

    // =====================================================
    // MAIN INTERFACE
    // =====================================================

    private void buildInterface() {
        setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(NAVY);
        header.setBorder(new EmptyBorder(20, 25, 20, 25));

        JLabel title = new JLabel("QUIZMASTER ADMIN");
        title.setFont(new Font("SansSerif", Font.BOLD, 23));
        title.setForeground(WHITE);

        JLabel user = new JLabel("Logged in: " + adminUsername);
        user.setFont(new Font("SansSerif", Font.PLAIN, 13));
        user.setForeground(WHITE);

        header.add(title, BorderLayout.WEST);
        header.add(user, BorderLayout.EAST);

        tabs = new JTabbedPane();
        tabs.setFont(new Font("SansSerif", Font.BOLD, 13));

        tabs.addTab("Dashboard", createDashboardTab());
        tabs.addTab("Quizzes", createQuizTab());
        tabs.addTab("Questions", createQuestionTab());
        tabs.addTab("Students", createStudentTab());
        tabs.addTab("Results", createResultsTab());

        add(header, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
    }

    // =====================================================
    // DASHBOARD
    // =====================================================

    private JPanel createDashboardTab() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(BG);
        panel.setBorder(new EmptyBorder(25, 25, 25, 25));

        JLabel heading = new JLabel("Dashboard Overview");
        heading.setFont(new Font("SansSerif", Font.BOLD, 24));
        heading.setForeground(NAVY);

        JPanel cards = new JPanel(new GridLayout(1, 3, 18, 18));
        cards.setBackground(BG);

        totalQuizzesLabel = new JLabel("0");
        totalStudentsLabel = new JLabel("0");
        totalAttemptsLabel = new JLabel("0");

        cards.add(createStatCard("Total Quizzes", totalQuizzesLabel));
        cards.add(createStatCard("Total Students", totalStudentsLabel));
        cards.add(createStatCard("Quiz Attempts", totalAttemptsLabel));

        JButton refresh = createButton("Refresh Dashboard", BLUE);
        refresh.addActionListener(e -> refreshAll());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(heading, BorderLayout.WEST);
        top.add(refresh, BorderLayout.EAST);

        JLabel note = new JLabel(
                "Manage quizzes, questions, students and results from the tabs above."
        );
        note.setForeground(TEXT);

        panel.add(top, BorderLayout.NORTH);
        panel.add(cards, BorderLayout.CENTER);
        panel.add(note, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createStatCard(String title, JLabel number) {
        JPanel card = new JPanel(new BorderLayout(8, 8));
        card.setBackground(WHITE);

        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(25, 20, 25, 20)
        ));

        JLabel name = new JLabel(title);
        name.setFont(new Font("SansSerif", Font.PLAIN, 14));
        name.setForeground(TEXT);

        number.setFont(new Font("SansSerif", Font.BOLD, 30));
        number.setForeground(BLUE);

        card.add(name, BorderLayout.NORTH);
        card.add(number, BorderLayout.CENTER);

        return card;
    }

    private void refreshDashboardStats() {
        try (Connection con = DBConnection.getConnection()) {

            totalQuizzesLabel.setText(
                    String.valueOf(getCount(con, "SELECT COUNT(*) FROM quizzes"))
            );

            totalStudentsLabel.setText(
                    String.valueOf(getCount(
                            con,
                            "SELECT COUNT(*) FROM users WHERE LOWER(role) = 'student'"
                    ))
            );

            totalAttemptsLabel.setText(
                    String.valueOf(getCount(con, "SELECT COUNT(*) FROM results"))
            );

        } catch (SQLException ex) {
            showError("Unable to load dashboard statistics", ex);
        }
    }

    private int getCount(Connection con, String sql) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt(1);
            }
        }

        return 0;
    }

    // =====================================================
    // QUIZ MANAGEMENT
    // =====================================================

    private JPanel createQuizTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(BG);
        panel.setBorder(new EmptyBorder(18, 18, 18, 18));

        quizTable = new JTable();
        quizTable.setRowHeight(28);
        quizTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JButton add = createButton("Create Quiz", GREEN);
        JButton edit = createButton("Edit Quiz", BLUE);
        JButton archive = createButton("Archive / Restore", BLUE);
        JButton calculator = createButton("Calculator Settings", BLUE);
        JButton questions = createButton("Manage Questions", BLUE);
        JButton delete = createButton("Delete Quiz", RED);
        JButton refresh = createButton("Refresh", NAVY);

        add.addActionListener(e -> createQuiz());
        edit.addActionListener(e -> editQuiz());
        archive.addActionListener(e -> toggleArchive());
        calculator.addActionListener(e -> editCalculatorSetting());

        questions.addActionListener(e -> {
            int id = getSelectedQuizId();

            if (id > 0) {
                selectedQuizId = id;
                tabs.setSelectedIndex(2);
                refreshQuestions();
            }
        });

        delete.addActionListener(e -> deleteQuiz());
        refresh.addActionListener(e -> refreshQuizzes());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        actions.setBackground(BG);

        actions.add(add);
        actions.add(edit);
        actions.add(archive);
        actions.add(calculator);
        actions.add(questions);
        actions.add(delete);
        actions.add(refresh);

        panel.add(new JScrollPane(quizTable), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);

        return panel;
    }

    private void refreshQuizzes() {
        String sql = """
                SELECT id, title, duration_minutes, access_code,
                       requires_access_code, is_archived,
                       calculator_allowed
                FROM quizzes
                ORDER BY id DESC
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            List<Object[]> rows = new ArrayList<>();

            while (rs.next()) {
                rows.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("title"),
                        rs.getInt("duration_minutes"),
                        rs.getBoolean("requires_access_code") ? "Yes" : "No",
                        rs.getBoolean("is_archived") ? "Yes" : "No",
                        rs.getBoolean("calculator_allowed") ? "Enabled" : "Disabled"
                });
            }

            quizTable.setModel(new DefaultTableModel(
                    rows.toArray(new Object[0][]),
                    new String[]{
                            "ID", "Title", "Duration (min)",
                            "Access Code Required", "Archived", "Calculator"
                    }
            ) {
                @Override
                public boolean isCellEditable(int row, int col) {
                    return false;
                }
            });

        } catch (SQLException ex) {
            showError("Unable to load quizzes", ex);
        }
    }

    private int getSelectedQuizId() {
        int row = quizTable.getSelectedRow();

        if (row < 0) {
            showMessage("Please select a quiz first.");
            return -1;
        }

        return Integer.parseInt(
                quizTable.getValueAt(row, 0).toString()
        );
    }

    private void createQuiz() {
        JTextField title = new JTextField();

        JSpinner duration = new JSpinner(
                new SpinnerNumberModel(10, 1, 600, 5)
        );

        JTextField accessCode = new JTextField();

        JCheckBox requireCode = new JCheckBox("Require access code");
        JCheckBox calculator = new JCheckBox("Allow scientific calculator");
        JCheckBox shuffleQuestions = new JCheckBox("Shuffle questions");
        JCheckBox shuffleOptions = new JCheckBox("Shuffle options");

        JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));

        form.add(new JLabel("Quiz title:"));
        form.add(title);
        form.add(new JLabel("Duration in minutes:"));
        form.add(duration);
        form.add(new JLabel("Access code:"));
        form.add(accessCode);
        form.add(requireCode);
        form.add(calculator);
        form.add(shuffleQuestions);
        form.add(shuffleOptions);

        int choice = JOptionPane.showConfirmDialog(
                this, form, "Create Quiz",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        if (title.getText().trim().isEmpty()) {
            showMessage("Quiz title cannot be empty.");
            return;
        }

        if (requireCode.isSelected()
                && accessCode.getText().trim().isEmpty()) {
            showMessage("Enter an access code or disable the requirement.");
            return;
        }

        String sql = """
                INSERT INTO quizzes
                    (title, duration_minutes, access_code,
                     requires_access_code, is_archived,
                     calculator_allowed, shuffle_questions,
                     shuffle_options)
                VALUES (?, ?, ?, ?, FALSE, ?, ?, ?)
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, title.getText().trim());
            ps.setInt(2, (Integer) duration.getValue());

            ps.setString(
                    3,
                    accessCode.getText().trim().isEmpty()
                            ? null : accessCode.getText().trim()
            );

            ps.setBoolean(4, requireCode.isSelected());
            ps.setBoolean(5, calculator.isSelected());
            ps.setBoolean(6, shuffleQuestions.isSelected());
            ps.setBoolean(7, shuffleOptions.isSelected());

            ps.executeUpdate();

            showMessage("Quiz created successfully.");
            refreshAll();

        } catch (SQLException ex) {
            showError("Unable to create quiz", ex);
        }
    }

    private void editQuiz() {
        int id = getSelectedQuizId();
        if (id < 0) return;

        String sql = """
                SELECT title, duration_minutes, access_code,
                       requires_access_code
                FROM quizzes
                WHERE id = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    showMessage("Quiz not found.");
                    return;
                }

                JTextField title = new JTextField(rs.getString("title"));

                JSpinner duration = new JSpinner(
                        new SpinnerNumberModel(
                                rs.getInt("duration_minutes"), 1, 600, 5
                        )
                );

                String existingCode = rs.getString("access_code");

                JTextField code = new JTextField(
                        existingCode == null ? "" : existingCode
                );

                JCheckBox requireCode = new JCheckBox(
                        "Require access code",
                        rs.getBoolean("requires_access_code")
                );

                JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));

                form.add(new JLabel("Title:"));
                form.add(title);
                form.add(new JLabel("Duration (minutes):"));
                form.add(duration);
                form.add(new JLabel("Access code:"));
                form.add(code);
                form.add(requireCode);

                int result = JOptionPane.showConfirmDialog(
                        this, form, "Edit Quiz",
                        JOptionPane.OK_CANCEL_OPTION
                );

                if (result != JOptionPane.OK_OPTION) return;

                if (title.getText().trim().isEmpty()) {
                    showMessage("Title cannot be empty.");
                    return;
                }

                if (requireCode.isSelected()
                        && code.getText().trim().isEmpty()) {
                    showMessage("Enter an access code.");
                    return;
                }

                String update = """
                        UPDATE quizzes
                        SET title = ?, duration_minutes = ?,
                            access_code = ?, requires_access_code = ?
                        WHERE id = ?
                        """;

                try (PreparedStatement updatePs =
                             con.prepareStatement(update)) {

                    updatePs.setString(1, title.getText().trim());
                    updatePs.setInt(2, (Integer) duration.getValue());

                    updatePs.setString(
                            3,
                            code.getText().trim().isEmpty()
                                    ? null : code.getText().trim()
                    );

                    updatePs.setBoolean(4, requireCode.isSelected());
                    updatePs.setInt(5, id);

                    updatePs.executeUpdate();
                }

                showMessage("Quiz updated.");
                refreshAll();
            }

        } catch (SQLException ex) {
            showError("Unable to edit quiz", ex);
        }
    }

    private void toggleArchive() {
        int id = getSelectedQuizId();
        if (id < 0) return;

        String sql = """
                UPDATE quizzes
                SET is_archived = NOT is_archived
                WHERE id = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();

            showMessage("Quiz archive status updated.");
            refreshAll();

        } catch (SQLException ex) {
            showError("Unable to change archive status", ex);
        }
    }

    private void editCalculatorSetting() {
        int id = getSelectedQuizId();
        if (id < 0) return;

        boolean current;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT calculator_allowed FROM quizzes WHERE id = ?"
             )) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return;
                current = rs.getBoolean("calculator_allowed");
            }

        } catch (SQLException ex) {
            showError("Unable to read calculator setting", ex);
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                current
                        ? "Calculator is enabled. Disable it?"
                        : "Calculator is disabled. Enable it?",
                "Calculator Setting",
                JOptionPane.YES_NO_OPTION
        );

        if (choice != JOptionPane.YES_OPTION) return;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE quizzes SET calculator_allowed = ? WHERE id = ?"
             )) {

            ps.setBoolean(1, !current);
            ps.setInt(2, id);
            ps.executeUpdate();

            showMessage("Calculator setting updated.");
            refreshAll();

        } catch (SQLException ex) {
            showError("Unable to update calculator setting", ex);
        }
    }

    private void deleteQuiz() {
        int id = getSelectedQuizId();
        if (id < 0) return;

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "This permanently deletes the quiz, its questions and its results. Continue?",
                "Confirm Deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                try (PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM questions WHERE quiz_id = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM results WHERE quiz_id = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM quizzes WHERE id = ?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }

                con.commit();

            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }

            showMessage("Quiz and associated questions/results deleted.");
            refreshAll();

        } catch (SQLException ex) {
            showError("Unable to delete quiz", ex);
        }
    }

    // =====================================================
    // QUESTION MANAGEMENT
    // =====================================================

    private JPanel createQuestionTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(BG);
        panel.setBorder(new EmptyBorder(18, 18, 18, 18));

        questionTable = new JTable();
        questionTable.setRowHeight(27);

        JButton add = createButton("Add Question", GREEN);
        JButton delete = createButton("Delete Question", RED);
        JButton chooseQuiz = createButton("Select Quiz", BLUE);
        JButton refresh = createButton("Refresh", NAVY);

        add.addActionListener(e -> addQuestion());
        delete.addActionListener(e -> deleteQuestion());
        chooseQuiz.addActionListener(e -> selectQuizForQuestions());
        refresh.addActionListener(e -> refreshQuestions());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        actions.setBackground(BG);

        actions.add(chooseQuiz);
        actions.add(add);
        actions.add(delete);
        actions.add(refresh);

        panel.add(new JScrollPane(questionTable), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);

        return panel;
    }

    private void selectQuizForQuestions() {
        String sql = "SELECT id, title FROM quizzes ORDER BY id";

        List<Integer> ids = new ArrayList<>();
        List<String> titles = new ArrayList<>();

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                ids.add(rs.getInt("id"));
                titles.add(rs.getInt("id") + " - " + rs.getString("title"));
            }

        } catch (SQLException ex) {
            showError("Unable to load quiz list", ex);
            return;
        }

        if (titles.isEmpty()) {
            showMessage("Create a quiz first.");
            return;
        }

        Object selected = JOptionPane.showInputDialog(
                this,
                "Select a quiz:",
                "Question Management",
                JOptionPane.QUESTION_MESSAGE,
                null,
                titles.toArray(),
                titles.get(0)
        );

        if (selected == null) return;

        int index = titles.indexOf(selected.toString());

        if (index < 0) return;

        selectedQuizId = ids.get(index);
        refreshQuestions();
    }

    private void refreshQuestions() {
        if (questionTable == null) return;

        if (selectedQuizId < 0) {
            questionTable.setModel(new DefaultTableModel(
                    new Object[][]{},
                    new String[]{
                            "ID", "Quiz ID", "Question", "Type",
                            "Marks", "Negative Marks"
                    }
            ));
            return;
        }

        String sql = """
                SELECT id, quiz_id, question_text, question_type,
                       marks, negative_marks
                FROM questions
                WHERE quiz_id = ?
                ORDER BY id
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, selectedQuizId);

            List<Object[]> rows = new ArrayList<>();

            try (ResultSet rs = executeQuestionQuery(ps)) {
                while (rs.next()) {
                    rows.add(new Object[]{
                            rs.getInt("id"),
                            rs.getInt("quiz_id"),
                            rs.getString("question_text"),
                            rs.getString("question_type"),
                            rs.getDouble("marks"),
                            rs.getDouble("negative_marks")
                    });
                }
            }

            questionTable.setModel(new DefaultTableModel(
                    rows.toArray(new Object[0][]),
                    new String[]{
                            "ID", "Quiz ID", "Question", "Type",
                            "Marks", "Negative Marks"
                    }
            ) {
                @Override
                public boolean isCellEditable(int row, int col) {
                    return false;
                }
            });

        } catch (SQLException ex) {
            showError("Unable to load questions", ex);
        }
    }

    private ResultSet executeQuestionQuery(PreparedStatement ps)
            throws SQLException {
        return ps.executeQuery();
    }

    private void addQuestion() {
        if (selectedQuizId < 0) {
            showMessage("Select a quiz first.");
            return;
        }

        JTextArea questionText = new JTextArea(4, 30);
        questionText.setLineWrap(true);
        questionText.setWrapStyleWord(true);

        JComboBox<String> type = new JComboBox<>(
                new String[]{"SINGLE", "MULTIPLE", "NUMERICAL"}
        );

        JTextField optionA = new JTextField();
        JTextField optionB = new JTextField();
        JTextField optionC = new JTextField();
        JTextField optionD = new JTextField();

        JComboBox<String> correctSingle = new JComboBox<>(
                new String[]{"A", "B", "C", "D"}
        );

        JCheckBox correctA = new JCheckBox("A");
        JCheckBox correctB = new JCheckBox("B");
        JCheckBox correctC = new JCheckBox("C");
        JCheckBox correctD = new JCheckBox("D");

        JTextField numericAnswer = new JTextField();
        JTextField tolerance = new JTextField("0");

        JSpinner marks = new JSpinner(
                new SpinnerNumberModel(1.0, 0.0, 1000.0, 0.5)
        );

        JSpinner negativeMarks = new JSpinner(
                new SpinnerNumberModel(0.0, 0.0, 1000.0, 0.25)
        );

        JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));

        form.add(new JLabel("Question text:"));
        form.add(new JScrollPane(questionText));

        form.add(new JLabel("Question type:"));
        form.add(type);

        form.add(new JLabel("Option A:"));
        form.add(optionA);
        form.add(new JLabel("Option B:"));
        form.add(optionB);
        form.add(new JLabel("Option C:"));
        form.add(optionC);
        form.add(new JLabel("Option D:"));
        form.add(optionD);

        form.add(new JLabel("Correct answer for SINGLE:"));
        form.add(correctSingle);

        form.add(new JLabel("Correct answers for MULTIPLE:"));

        JPanel multiple = new JPanel(new FlowLayout(FlowLayout.LEFT));
        multiple.add(correctA);
        multiple.add(correctB);
        multiple.add(correctC);
        multiple.add(correctD);

        form.add(multiple);

        form.add(new JLabel("Correct numerical answer:"));
        form.add(numericAnswer);

        form.add(new JLabel("Numerical tolerance:"));
        form.add(tolerance);

        form.add(new JLabel("Marks:"));
        form.add(marks);

        form.add(new JLabel("Negative marks:"));
        form.add(negativeMarks);

        type.addActionListener(e -> {
            String selectedType = String.valueOf(type.getSelectedItem());

            boolean numerical = "NUMERICAL".equals(selectedType);
            boolean multipleType = "MULTIPLE".equals(selectedType);

            optionA.setEnabled(!numerical);
            optionB.setEnabled(!numerical);
            optionC.setEnabled(!numerical);
            optionD.setEnabled(!numerical);

            correctSingle.setEnabled(!numerical && !multipleType);

            correctA.setEnabled(multipleType);
            correctB.setEnabled(multipleType);
            correctC.setEnabled(multipleType);
            correctD.setEnabled(multipleType);

            numericAnswer.setEnabled(numerical);
            tolerance.setEnabled(numerical);
        });

        type.setSelectedItem("SINGLE");

        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setPreferredSize(new Dimension(470, 650));

        int result = JOptionPane.showConfirmDialog(
                this,
                formScroll,
                "Add Question",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) return;

        String text = questionText.getText().trim();
        String selectedType = String.valueOf(type.getSelectedItem());

        if (text.isEmpty()) {
            showMessage("Question text is required.");
            return;
        }

        String a = optionA.getText().trim();
        String b = optionB.getText().trim();
        String c = optionC.getText().trim();
        String d = optionD.getText().trim();

        String correctOption = null;
        String correctOptions = null;
        Double answer = null;
        double numericTolerance = 0;

        if ("NUMERICAL".equals(selectedType)) {
            if (numericAnswer.getText().trim().isEmpty()) {
                showMessage("Enter the correct numerical answer.");
                return;
            }

            try {
                answer = Double.parseDouble(numericAnswer.getText().trim());
                numericTolerance = Double.parseDouble(tolerance.getText().trim());

                if (!Double.isFinite(answer)
                        || !Double.isFinite(numericTolerance)
                        || numericTolerance < 0) {
                    showMessage("Enter valid numbers. Tolerance cannot be negative.");
                    return;
                }

            } catch (NumberFormatException ex) {
                showMessage("Numerical answer and tolerance must be numbers.");
                return;
            }

        } else {
            if (a.isEmpty() || b.isEmpty() || c.isEmpty() || d.isEmpty()) {
                showMessage("Fill all four options.");
                return;
            }

            if ("SINGLE".equals(selectedType)) {
                correctOption = String.valueOf(correctSingle.getSelectedItem());

            } else {
                List<String> selected = new ArrayList<>();

                if (correctA.isSelected()) selected.add("A");
                if (correctB.isSelected()) selected.add("B");
                if (correctC.isSelected()) selected.add("C");
                if (correctD.isSelected()) selected.add("D");

                if (selected.size() < 2) {
                    showMessage("Select at least two correct answers for MULTIPLE.");
                    return;
                }

                correctOptions = String.join(",", selected);
            }
        }

        double marksValue = ((Number) marks.getValue()).doubleValue();
        double negativeValue = ((Number) negativeMarks.getValue()).doubleValue();

        if (marksValue <= 0) {
            showMessage("Marks must be greater than zero.");
            return;
        }

        String sql = """
                INSERT INTO questions
                    (quiz_id, question_text, option_a, option_b,
                     option_c, option_d, correct_option,
                     question_type, correct_options,
                     correct_numeric_answer, numeric_tolerance,
                     marks, negative_marks)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, selectedQuizId);
            ps.setString(2, text);

            ps.setString(3, a.isEmpty() ? null : a);
            ps.setString(4, b.isEmpty() ? null : b);
            ps.setString(5, c.isEmpty() ? null : c);
            ps.setString(6, d.isEmpty() ? null : d);

            ps.setString(7, correctOption);
            ps.setString(8, selectedType);
            ps.setString(9, correctOptions);

            if (answer == null) {
                ps.setNull(10, Types.DECIMAL);
            } else {
                ps.setDouble(10, answer);
            }

            ps.setDouble(11, numericTolerance);
            ps.setDouble(12, marksValue);
            ps.setDouble(13, negativeValue);

            ps.executeUpdate();

            showMessage("Question added successfully.");
            refreshQuestions();

        } catch (SQLException ex) {
            showError("Unable to add question", ex);
        }
    }

    private void deleteQuestion() {
        int row = questionTable.getSelectedRow();

        if (row < 0) {
            showMessage("Select a question first.");
            return;
        }

        int id = Integer.parseInt(
                questionTable.getValueAt(row, 0).toString()
        );

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Delete this question?",
                "Confirm",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm != JOptionPane.YES_OPTION) return;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "DELETE FROM questions WHERE id = ?"
             )) {

            ps.setInt(1, id);
            ps.executeUpdate();

            showMessage("Question deleted.");
            refreshQuestions();

        } catch (SQLException ex) {
            showError("Unable to delete question", ex);
        }
    }

    // =====================================================
    // STUDENTS
    // =====================================================

    private JPanel createStudentTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(BG);
        panel.setBorder(new EmptyBorder(18, 18, 18, 18));

        studentTable = new JTable();
        studentTable.setRowHeight(27);

        JButton refresh = createButton("Refresh Students", BLUE);
        refresh.addActionListener(e -> refreshStudents());

        panel.add(new JScrollPane(studentTable), BorderLayout.CENTER);
        panel.add(refresh, BorderLayout.SOUTH);

        return panel;
    }

    private void refreshStudents() {
        String sql = """
                SELECT id, username, full_name, email, mobile, created_at
                FROM users
                WHERE LOWER(role) = 'student'
                ORDER BY id DESC
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            List<Object[]> rows = new ArrayList<>();

            while (rs.next()) {
                rows.add(new Object[]{
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("full_name"),
                        rs.getString("email"),
                        rs.getString("mobile"),
                        rs.getTimestamp("created_at")
                });
            }

            studentTable.setModel(new DefaultTableModel(
                    rows.toArray(new Object[0][]),
                    new String[]{
                            "ID", "Username", "Full Name",
                            "Email", "Mobile", "Created"
                    }
            ) {
                @Override
                public boolean isCellEditable(int row, int col) {
                    return false;
                }
            });

        } catch (SQLException ex) {
            showError("Unable to load students", ex);
        }
    }

    // =====================================================
    // RESULTS
    // =====================================================

    private JPanel createResultsTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(BG);
        panel.setBorder(new EmptyBorder(18, 18, 18, 18));

        resultTable = new JTable();
        resultTable.setRowHeight(27);

        JButton refresh = createButton("Refresh Results", BLUE);
        refresh.addActionListener(e -> refreshResults());

        panel.add(new JScrollPane(resultTable), BorderLayout.CENTER);
        panel.add(refresh, BorderLayout.SOUTH);

        return panel;
    }

    private void refreshResults() {
        String sql = """
                SELECT r.id, r.user_id, u.username,
                       r.quiz_id, q.title, r.score,
                       r.total_questions, r.attempted_at
                FROM results r
                LEFT JOIN users u ON u.id = r.user_id
                LEFT JOIN quizzes q ON q.id = r.quiz_id
                ORDER BY r.attempted_at DESC
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            List<Object[]> rows = new ArrayList<>();

            while (rs.next()) {
                rows.add(new Object[]{
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("username"),
                        rs.getInt("quiz_id"),
                        rs.getString("title"),
                        rs.getDouble("score"),
                        rs.getInt("total_questions"),
                        rs.getTimestamp("attempted_at")
                });
            }

            resultTable.setModel(new DefaultTableModel(
                    rows.toArray(new Object[0][]),
                    new String[]{
                            "Result ID", "User ID", "Username",
                            "Quiz ID", "Quiz", "Score",
                            "Total Questions", "Attempted At"
                    }
            ) {
                @Override
                public boolean isCellEditable(int row, int col) {
                    return false;
                }
            });

        } catch (SQLException ex) {
            showError("Unable to load results", ex);
        }
    }

    // =====================================================
    // REFRESH
    // =====================================================

    private void refreshAll() {
        refreshQuizzes();
        refreshQuestions();
        refreshStudents();
        refreshResults();
        refreshDashboardStats();
    }

    // =====================================================
    // COMMON HELPERS
    // =====================================================

    private JButton createButton(String text, Color color) {
        JButton button = new JButton(text);

        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setForeground(WHITE);
        button.setBackground(color);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setBorder(new EmptyBorder(10, 13, 10, 13));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        return button;
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "QuizMaster",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void showError(String message, Exception ex) {
        ex.printStackTrace();

        JOptionPane.showMessageDialog(
                this,
                message + ":\n" + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
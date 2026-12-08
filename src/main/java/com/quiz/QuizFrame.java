package com.quiz;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.sql.*;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class QuizFrame extends JFrame {

    private static final Color NAVY = new Color(24, 39, 75);
    private static final Color BLUE = new Color(55, 100, 220);
    private static final Color GREEN = new Color(35, 155, 100);
    private static final Color ORANGE = new Color(230, 145, 35);
    private static final Color BG = new Color(245, 247, 252);
    private static final Color TEXT = new Color(35, 45, 65);
    private static final Color MUTED = new Color(115, 125, 145);
    private static final Color BORDER = new Color(225, 230, 240);
    private static final Color WHITE = Color.WHITE;

    private final int userId;
    private final int quizId;

    private final List<Question> questions = new ArrayList<>();
    private final List<JButton> paletteButtons = new ArrayList<>();

    private int currentQuestion;
    private int timeRemaining = 600;

    private boolean quizFinished;
    private boolean calculatorAllowed;
    private boolean degreesMode = true;

    private javax.swing.Timer countdownTimer;

    private JLabel timerLabel;
    private JLabel questionNumberLabel;
    private JLabel questionTextLabel;
    private JLabel progressTextLabel;
    private JLabel answeredCountLabel;
    private JLabel percentageLabel;
    private JLabel marksLabel;
    private JLabel questionTypeLabel;
    private JLabel instructionLabel;

    private JProgressBar progressBar;
    private JPanel answerPanel;

    private JTextField numericalAnswerField;

    private final List<JCheckBox> checkBoxes = new ArrayList<>();
    private final List<JRadioButton> radioButtons = new ArrayList<>();

    private JButton previousButton;
    private JButton nextButton;
    private JButton submitButton;
    private JButton reviewButton;
    private JButton clearButton;

    public QuizFrame(int userId, int quizId) {

        this.userId = userId;
        this.quizId = quizId;

        setTitle("QuizMaster | Online Assessment");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1200, 790);
        setMinimumSize(new Dimension(950, 650));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);

        if (!loadQuizSettings() || !loadQuestions()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to load the quiz. Please check your database.",
                    "Quiz Error",
                    JOptionPane.ERROR_MESSAGE
            );
            dispose();
            return;
        }

        if (questions.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "This quiz does not contain any questions.",
                    "No Questions",
                    JOptionPane.INFORMATION_MESSAGE
            );
            dispose();
            return;
        }

        buildInterface();
        showQuestion(0);
        startCountdown();

        setVisible(true);
    }

    // =====================================================
    // DATABASE
    // =====================================================

    private boolean loadQuizSettings() {

        String sql = """
                SELECT duration_minutes, calculator_allowed
                FROM quizzes
                WHERE id = ?
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, quizId);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return false;
                }

                timeRemaining = Math.max(
                        1, rs.getInt("duration_minutes")
                ) * 60;

                calculatorAllowed =
                        rs.getBoolean("calculator_allowed");
            }

            return true;

        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    private boolean loadQuestions() {

        String sql = """
                SELECT id, question_text, option_a, option_b,
                       option_c, option_d, correct_option,
                       question_type, correct_options,
                       correct_numeric_answer, numeric_tolerance,
                       marks, negative_marks
                FROM questions
                WHERE quiz_id = ?
                ORDER BY id
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, quizId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Question q = new Question();

                    q.id = rs.getInt("id");
                    q.text = safe(rs.getString("question_text"));

                    q.options = new String[]{
                            safe(rs.getString("option_a")),
                            safe(rs.getString("option_b")),
                            safe(rs.getString("option_c")),
                            safe(rs.getString("option_d"))
                    };

                    q.type = safe(
                            rs.getString("question_type")
                    ).toUpperCase(Locale.ROOT);

                    if (!q.type.equals("SINGLE")
                            && !q.type.equals("MULTIPLE")
                            && !q.type.equals("NUMERICAL")) {
                        q.type = "SINGLE";
                    }

                    q.correctOption = safe(
                            rs.getString("correct_option")
                    ).trim().toUpperCase(Locale.ROOT);

                    String multiple = rs.getString("correct_options");

                    if (multiple != null && !multiple.isBlank()) {
                        for (String value : multiple.split(",")) {
                            String option = value.trim()
                                    .toUpperCase(Locale.ROOT);

                            if (option.matches("[A-D]")) {
                                q.correctOptions.add(option);
                            }
                        }
                    }

                    double numeric = rs.getDouble(
                            "correct_numeric_answer"
                    );

                    q.numericAnswer = rs.wasNull() ? null : numeric;

                    q.tolerance = Math.max(
                            0, rs.getDouble("numeric_tolerance")
                    );

                    q.marks = Math.max(
                            0, rs.getDouble("marks")
                    );

                    q.negativeMarks = Math.max(
                            0, rs.getDouble("negative_marks")
                    );

                    // Keep old questions compatible.
                    if (q.marks == 0) {
                        q.marks = 1;
                    }

                    questions.add(q);
                }
            }

            return true;

        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    // =====================================================
    // MAIN INTERFACE
    // =====================================================

    private void buildInterface() {

        setLayout(new BorderLayout());

        add(createHeader(), BorderLayout.NORTH);
        add(createMainContent(), BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);
    }

    private JPanel createHeader() {

        JPanel header = new JPanel(new BorderLayout(20, 10));
        header.setBackground(NAVY);
        header.setBorder(new EmptyBorder(16, 24, 16, 24));

        JPanel titlePanel = new JPanel();
        titlePanel.setOpaque(false);
        titlePanel.setLayout(
                new BoxLayout(titlePanel, BoxLayout.Y_AXIS)
        );

        JLabel title = new JLabel("QUIZMASTER");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(WHITE);

        JLabel subtitle = new JLabel(
                "Online Assessment  •  Read each question carefully"
        );
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(new Color(205, 215, 240));

        titlePanel.add(title);
        titlePanel.add(Box.createVerticalStrut(5));
        titlePanel.add(subtitle);

        JPanel timerPanel = new JPanel();
        timerPanel.setLayout(
                new BoxLayout(timerPanel, BoxLayout.Y_AXIS)
        );
        timerPanel.setBackground(new Color(39, 56, 96));
        timerPanel.setBorder(new EmptyBorder(8, 18, 8, 18));

        JLabel heading = new JLabel("TIME REMAINING");
        heading.setFont(new Font("SansSerif", Font.BOLD, 10));
        heading.setForeground(new Color(205, 215, 240));
        heading.setAlignmentX(Component.CENTER_ALIGNMENT);

        timerLabel = new JLabel("10:00");
        timerLabel.setFont(new Font("Monospaced", Font.BOLD, 24));
        timerLabel.setForeground(WHITE);
        timerLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        timerPanel.add(heading);
        timerPanel.add(Box.createVerticalStrut(3));
        timerPanel.add(timerLabel);

        header.add(titlePanel, BorderLayout.WEST);
        header.add(timerPanel, BorderLayout.EAST);

        return header;
    }

    private JPanel createMainContent() {

        JPanel main = new JPanel(new BorderLayout(16, 0));
        main.setBackground(BG);
        main.setBorder(new EmptyBorder(16, 18, 16, 18));

        main.add(createQuestionPalette(), BorderLayout.WEST);
        main.add(createQuestionArea(), BorderLayout.CENTER);

        return main;
    }

    // =====================================================
    // QUESTION PALETTE
    // =====================================================

    private JPanel createQuestionPalette() {

        JPanel sidebar = new JPanel(new BorderLayout(0, 12));
        sidebar.setBackground(WHITE);
        sidebar.setPreferredSize(new Dimension(230, 0));

        sidebar.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(16, 14, 16, 14)
        ));

        JLabel heading = new JLabel("QUESTION PALETTE");
        heading.setFont(new Font("SansSerif", Font.BOLD, 13));
        heading.setForeground(NAVY);

        JLabel instruction = new JLabel("Select a question");
        instruction.setFont(new Font("SansSerif", Font.PLAIN, 11));
        instruction.setForeground(MUTED);

        JPanel headingPanel = new JPanel();
        headingPanel.setOpaque(false);
        headingPanel.setLayout(
                new BoxLayout(headingPanel, BoxLayout.Y_AXIS)
        );

        headingPanel.add(heading);
        headingPanel.add(Box.createVerticalStrut(5));
        headingPanel.add(instruction);

        JPanel palette = new JPanel(new GridBagLayout());
        palette.setBackground(WHITE);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);

        for (int i = 0; i < questions.size(); i++) {

            final int index = i;

            JButton button = new JButton(String.valueOf(i + 1));
            button.setPreferredSize(new Dimension(35, 35));
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            button.setFocusPainted(false);
            button.setOpaque(true);
            button.setCursor(Cursor.getPredefinedCursor(
                    Cursor.HAND_CURSOR
            ));

            button.addActionListener(e -> {
                if (!quizFinished) {
                    saveCurrentAnswer();
                    showQuestion(index);
                }
            });

            paletteButtons.add(button);

            gbc.gridx = i % 4;
            gbc.gridy = i / 4;

            palette.add(button, gbc);
        }

        JScrollPane scroll = new JScrollPane(palette);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER
        );
        scroll.getViewport().setBackground(WHITE);

        JPanel legend = new JPanel();
        legend.setBackground(WHITE);
        legend.setLayout(new BoxLayout(legend, BoxLayout.Y_AXIS));
        legend.setBorder(new EmptyBorder(8, 0, 0, 0));

        legend.add(createLegendItem(BLUE, "Current question"));
        legend.add(Box.createVerticalStrut(7));
        legend.add(createLegendItem(GREEN, "Answered"));
        legend.add(Box.createVerticalStrut(7));
        legend.add(createLegendItem(ORANGE, "Marked for review"));
        legend.add(Box.createVerticalStrut(7));
        legend.add(createLegendItem(
                new Color(240, 243, 249), "Not answered"
        ));

        answeredCountLabel = new JLabel();
        answeredCountLabel.setFont(
                new Font("SansSerif", Font.BOLD, 12)
        );
        answeredCountLabel.setForeground(TEXT);
        answeredCountLabel.setBorder(new EmptyBorder(15, 0, 0, 0));

        percentageLabel = new JLabel("0% completed");
        percentageLabel.setFont(
                new Font("SansSerif", Font.PLAIN, 11)
        );
        percentageLabel.setForeground(MUTED);

        JPanel bottom = new JPanel();
        bottom.setBackground(WHITE);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.add(legend);
        bottom.add(answeredCountLabel);
        bottom.add(Box.createVerticalStrut(5));
        bottom.add(percentageLabel);

        sidebar.add(headingPanel, BorderLayout.NORTH);
        sidebar.add(scroll, BorderLayout.CENTER);
        sidebar.add(bottom, BorderLayout.SOUTH);

        return sidebar;
    }

    private JPanel createLegendItem(Color color, String text) {

        JPanel row = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 8, 0)
        );
        row.setBackground(WHITE);

        JPanel square = new JPanel();
        square.setPreferredSize(new Dimension(13, 13));
        square.setBackground(color);
        square.setBorder(new LineBorder(BORDER));

        JLabel label = new JLabel(text);
        label.setFont(new Font("SansSerif", Font.PLAIN, 11));
        label.setForeground(TEXT);

        row.add(square);
        row.add(label);

        return row;
    }

    // =====================================================
    // QUESTION AREA
    // =====================================================

    private JPanel createQuestionArea() {

        JPanel area = new JPanel(new BorderLayout(0, 14));
        area.setBackground(BG);

        JPanel progressPanel = new JPanel(new BorderLayout(0, 9));
        progressPanel.setBackground(WHITE);
        progressPanel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(13, 18, 13, 18)
        ));

        JPanel labels = new JPanel(new BorderLayout());
        labels.setOpaque(false);

        JLabel caption = new JLabel("ANSWER PROGRESS");
        caption.setFont(new Font("SansSerif", Font.BOLD, 10));
        caption.setForeground(MUTED);

        progressTextLabel = new JLabel();
        progressTextLabel.setFont(
                new Font("SansSerif", Font.BOLD, 13)
        );
        progressTextLabel.setForeground(NAVY);

        labels.add(caption, BorderLayout.WEST);
        labels.add(progressTextLabel, BorderLayout.EAST);

        progressBar = new JProgressBar(0, questions.size());
        progressBar.setStringPainted(false);
        progressBar.setForeground(BLUE);
        progressBar.setBackground(new Color(235, 239, 248));
        progressBar.setPreferredSize(new Dimension(100, 8));
        progressBar.setBorderPainted(false);

        progressPanel.add(labels, BorderLayout.NORTH);
        progressPanel.add(progressBar, BorderLayout.CENTER);

        JPanel card = new JPanel(new BorderLayout(0, 18));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(22, 24, 18, 24)
        ));

        JPanel questionHeading = new JPanel(new BorderLayout(10, 0));
        questionHeading.setOpaque(false);

        questionNumberLabel = new JLabel("QUESTION 01");
        questionNumberLabel.setFont(
                new Font("SansSerif", Font.BOLD, 12)
        );
        questionNumberLabel.setForeground(BLUE);

        marksLabel = new JLabel("1 mark");
        marksLabel.setFont(
                new Font("SansSerif", Font.BOLD, 12)
        );
        marksLabel.setForeground(MUTED);

        questionTypeLabel = new JLabel();
        questionTypeLabel.setFont(
                new Font("SansSerif", Font.PLAIN, 11)
        );
        questionTypeLabel.setForeground(MUTED);

        JPanel headingRight = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0)
        );
        headingRight.setOpaque(false);
        headingRight.add(questionTypeLabel);
        headingRight.add(marksLabel);

        questionHeading.add(questionNumberLabel, BorderLayout.WEST);
        questionHeading.add(headingRight, BorderLayout.EAST);

        questionTextLabel = new JLabel();
        questionTextLabel.setFont(
                new Font("SansSerif", Font.BOLD, 19)
        );
        questionTextLabel.setForeground(TEXT);
        questionTextLabel.setVerticalAlignment(SwingConstants.TOP);

        JPanel questionTop = new JPanel(new BorderLayout(0, 15));
        questionTop.setOpaque(false);
        questionTop.add(questionHeading, BorderLayout.NORTH);
        questionTop.add(questionTextLabel, BorderLayout.CENTER);

        answerPanel = new JPanel();
        answerPanel.setBackground(WHITE);
        answerPanel.setLayout(
                new BoxLayout(answerPanel, BoxLayout.Y_AXIS)
        );

        instructionLabel = new JLabel();
        instructionLabel.setFont(
                new Font("SansSerif", Font.PLAIN, 11)
        );
        instructionLabel.setForeground(MUTED);

        JPanel bottom = new JPanel(new BorderLayout(10, 0));
        bottom.setOpaque(false);
        bottom.add(instructionLabel, BorderLayout.CENTER);

        JButton calculatorButton = createButton(
                "Scientific Calculator",
                new Color(240, 243, 250),
                NAVY
        );

        calculatorButton.addActionListener(e -> openCalculator());

        if (calculatorAllowed) {
            bottom.add(calculatorButton, BorderLayout.EAST);
        }

        card.add(questionTop, BorderLayout.NORTH);
        card.add(answerPanel, BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);

        area.add(progressPanel, BorderLayout.NORTH);
        area.add(card, BorderLayout.CENTER);

        return area;
    }

    // =====================================================
    // ANSWER CONTROLS
    // =====================================================

    private void buildAnswerControls(Question q) {

        answerPanel.removeAll();
        checkBoxes.clear();
        radioButtons.clear();
        numericalAnswerField = null;

        if ("NUMERICAL".equals(q.type)) {
            buildNumericalControls(q);
        } else if ("MULTIPLE".equals(q.type)) {
            buildMultipleControls(q);
        } else {
            buildSingleControls(q);
        }

        answerPanel.revalidate();
        answerPanel.repaint();
    }

    private void buildSingleControls(Question q) {

        ButtonGroup group = new ButtonGroup();

        for (int i = 0; i < 4; i++) {

            final String letter = String.valueOf((char) ('A' + i));

            JRadioButton radio = new JRadioButton(
                    letter + "     " + q.options[i]
            );

            radio.setFont(new Font("SansSerif", Font.PLAIN, 14));
            radio.setForeground(TEXT);
            radio.setBackground(WHITE);
            radio.setFocusPainted(false);
            radio.setOpaque(true);
            radio.setAlignmentX(Component.LEFT_ALIGNMENT);
            radio.setBorder(new EmptyBorder(12, 12, 12, 12));
            radio.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

            radio.addActionListener(e -> {
                if (!quizFinished) {
                    q.selectedSingle = letter;
                    updatePalette();
                    updateProgress();
                }
            });

            group.add(radio);
            radioButtons.add(radio);

            answerPanel.add(radio);
            answerPanel.add(Box.createVerticalStrut(7));
        }

        if (q.selectedSingle != null) {
            int selected = q.selectedSingle.charAt(0) - 'A';

            if (selected >= 0 && selected < radioButtons.size()) {
                radioButtons.get(selected).setSelected(true);
            }
        }

        instructionLabel.setText("Select one answer.");
    }

    private void buildMultipleControls(Question q) {

        JLabel hint = new JLabel("Select all options that apply.");
        hint.setFont(new Font("SansSerif", Font.ITALIC, 12));
        hint.setForeground(MUTED);

        answerPanel.add(hint);
        answerPanel.add(Box.createVerticalStrut(10));

        for (int i = 0; i < 4; i++) {

            final String letter = String.valueOf((char) ('A' + i));

            JCheckBox check = new JCheckBox(
                    letter + "     " + q.options[i]
            );

            check.setFont(new Font("SansSerif", Font.PLAIN, 14));
            check.setForeground(TEXT);
            check.setBackground(WHITE);
            check.setFocusPainted(false);
            check.setOpaque(true);
            check.setAlignmentX(Component.LEFT_ALIGNMENT);
            check.setBorder(new EmptyBorder(12, 12, 12, 12));
            check.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
            check.setSelected(q.selectedMultiple.contains(letter));

            check.addActionListener(e -> {
                if (!quizFinished) {
                    if (check.isSelected()) {
                        q.selectedMultiple.add(letter);
                    } else {
                        q.selectedMultiple.remove(letter);
                    }

                    updatePalette();
                    updateProgress();
                }
            });

            checkBoxes.add(check);
            answerPanel.add(check);
            answerPanel.add(Box.createVerticalStrut(7));
        }

        instructionLabel.setText("Multiple answers may be correct.");
    }

    private void buildNumericalControls(Question q) {

        JLabel hint = new JLabel(
                "Enter your numerical answer below."
        );
        hint.setFont(new Font("SansSerif", Font.PLAIN, 13));
        hint.setForeground(MUTED);

        numericalAnswerField = new JTextField();
        numericalAnswerField.setFont(
                new Font("SansSerif", Font.PLAIN, 17)
        );
        numericalAnswerField.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 48)
        );
        numericalAnswerField.setBorder(
                BorderFactory.createCompoundBorder(
                        new LineBorder(BORDER, 1, true),
                        new EmptyBorder(10, 12, 10, 12)
                )
        );

        numericalAnswerField.setText(
                q.numericResponse == null ? "" : q.numericResponse
        );

        numericalAnswerField.getDocument().addDocumentListener(
                new DocumentListener() {

                    private void changed() {
                        q.numericResponse =
                                numericalAnswerField.getText();

                        updatePalette();
                        updateProgress();
                    }

                    @Override
                    public void insertUpdate(DocumentEvent e) {
                        changed();
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {
                        changed();
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {
                        changed();
                    }
                }
        );

        answerPanel.add(hint);
        answerPanel.add(Box.createVerticalStrut(12));
        answerPanel.add(numericalAnswerField);

        if (calculatorAllowed) {
            answerPanel.add(Box.createVerticalStrut(12));
            answerPanel.add(createNumericKeypad());
        }

        instructionLabel.setText(
                "Enter a number. Decimal values are supported."
        );
    }

    private JPanel createNumericKeypad() {

        JPanel panel = new JPanel(new GridLayout(4, 3, 6, 6));
        panel.setBackground(WHITE);
        panel.setMaximumSize(new Dimension(300, 180));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);

        String[] keys = {
                "7", "8", "9",
                "4", "5", "6",
                "1", "2", "3",
                "0", ".", "⌫"
        };

        for (String key : keys) {

            JButton button = new JButton(key);
            button.setFont(new Font("SansSerif", Font.BOLD, 14));
            button.setFocusPainted(false);

            button.addActionListener(e -> {

                if (numericalAnswerField == null) {
                    return;
                }

                String current = numericalAnswerField.getText();

                if ("⌫".equals(key)) {

                    if (!current.isEmpty()) {
                        numericalAnswerField.setText(
                                current.substring(0, current.length() - 1)
                        );
                    }

                } else if (".".equals(key)) {

                    if (!current.contains(".")) {
                        numericalAnswerField.setText(current + ".");
                    }

                } else {
                    numericalAnswerField.setText(current + key);
                }
            });

            panel.add(button);
        }

        return panel;
    }

    // =====================================================
    // NAVIGATION
    // =====================================================

    private void showQuestion(int index) {

        if (index < 0 || index >= questions.size() || quizFinished) {
            return;
        }

        currentQuestion = index;

        Question q = questions.get(index);

        questionNumberLabel.setText(
                String.format("QUESTION %02d", index + 1)
        );

        questionTextLabel.setText(
                "<html><div style='width:600px; line-height:1.5;'>"
                        + escapeHtml(q.text)
                        + "</div></html>"
        );

        marksLabel.setText(
                formatNumber(q.marks) + " mark"
                        + (q.marks == 1.0 ? "" : "s")
                        + (q.negativeMarks > 0
                        ? "  |  -" + formatNumber(q.negativeMarks)
                        : "")
        );

        questionTypeLabel.setText(switch (q.type) {
            case "MULTIPLE" -> "MULTIPLE SELECT";
            case "NUMERICAL" -> "NUMERICAL";
            default -> "SINGLE SELECT";
        });

        buildAnswerControls(q);

        previousButton.setEnabled(index > 0);
        nextButton.setEnabled(index < questions.size() - 1);

        reviewButton.setText(
                q.markedForReview ? "Unmark Review" : "Mark for Review"
        );

        updatePalette();
        updateProgress();
    }

    private void saveCurrentAnswer() {

        if (questions.isEmpty()) {
            return;
        }

        Question q = questions.get(currentQuestion);

        if ("SINGLE".equals(q.type)) {

            for (int i = 0; i < radioButtons.size(); i++) {
                if (radioButtons.get(i).isSelected()) {
                    q.selectedSingle =
                            String.valueOf((char) ('A' + i));
                    break;
                }
            }

        } else if ("MULTIPLE".equals(q.type)) {

            q.selectedMultiple.clear();

            for (int i = 0; i < checkBoxes.size(); i++) {
                if (checkBoxes.get(i).isSelected()) {
                    q.selectedMultiple.add(
                            String.valueOf((char) ('A' + i))
                    );
                }
            }

        } else if ("NUMERICAL".equals(q.type)
                && numericalAnswerField != null) {

            q.numericResponse =
                    numericalAnswerField.getText().trim();
        }
    }

    private boolean isAnswered(Question q) {

        if ("NUMERICAL".equals(q.type)) {
            return q.numericResponse != null
                    && !q.numericResponse.isBlank();
        }

        if ("MULTIPLE".equals(q.type)) {
            return !q.selectedMultiple.isEmpty();
        }

        return q.selectedSingle != null
                && !q.selectedSingle.isBlank();
    }

    private int getAnsweredCount() {

        int count = 0;

        for (Question q : questions) {
            if (isAnswered(q)) {
                count++;
            }
        }

        return count;
    }

    private void updateProgress() {

        int answered = getAnsweredCount();

        progressBar.setValue(answered);

        progressTextLabel.setText(
                answered + " of " + questions.size() + " answered"
        );

        int percentage = (int) Math.round(
                answered * 100.0 / questions.size()
        );

        answeredCountLabel.setText(
                "Answered: " + answered + " / " + questions.size()
        );

        percentageLabel.setText(percentage + "% completed");
    }

    private void updatePalette() {

        for (int i = 0; i < questions.size(); i++) {

            Question q = questions.get(i);
            JButton button = paletteButtons.get(i);

            if (i == currentQuestion) {

                button.setBackground(BLUE);
                button.setForeground(WHITE);
                button.setBorder(new LineBorder(BLUE, 2, true));

            } else if (q.markedForReview) {

                button.setBackground(ORANGE);
                button.setForeground(WHITE);
                button.setBorder(new LineBorder(ORANGE, 1, true));

            } else if (isAnswered(q)) {

                button.setBackground(GREEN);
                button.setForeground(WHITE);
                button.setBorder(new LineBorder(GREEN, 1, true));

            } else {

                button.setBackground(new Color(240, 243, 249));
                button.setForeground(TEXT);
                button.setBorder(new LineBorder(BORDER, 1, true));
            }

            button.setOpaque(true);
            button.setContentAreaFilled(true);
            button.setFocusPainted(false);
        }
    }

    private String escapeHtml(String text) {

        if (text == null) {
            return "";
        }

        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("\n", "<br>");
    }

    private String formatNumber(double value) {
        return new DecimalFormat("0.##").format(value);
    }

    // =====================================================
    // FOOTER
    // =====================================================

    private JPanel createFooter() {

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(WHITE);

        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                new EmptyBorder(12, 22, 12, 22)
        ));

        previousButton = createButton("← Previous", WHITE, NAVY);
        nextButton = createButton("Next →", BLUE, WHITE);
        submitButton = createButton("Submit Quiz", GREEN, WHITE);

        reviewButton = createButton(
                "Mark for Review",
                new Color(255, 243, 224),
                NAVY
        );

        clearButton = createButton(
                "Clear Response",
                new Color(240, 243, 249),
                NAVY
        );

        previousButton.addActionListener(e -> {
            if (currentQuestion > 0 && !quizFinished) {
                saveCurrentAnswer();
                showQuestion(currentQuestion - 1);
            }
        });

        nextButton.addActionListener(e -> {
            if (currentQuestion < questions.size() - 1 && !quizFinished) {
                saveCurrentAnswer();
                showQuestion(currentQuestion + 1);
            }
        });

        reviewButton.addActionListener(e -> {

            if (quizFinished) {
                return;
            }

            Question q = questions.get(currentQuestion);
            q.markedForReview = !q.markedForReview;

            reviewButton.setText(
                    q.markedForReview ? "Unmark Review" : "Mark for Review"
            );

            updatePalette();
        });

        clearButton.addActionListener(e -> {

            if (quizFinished) {
                return;
            }

            Question q = questions.get(currentQuestion);

            q.selectedSingle = null;
            q.selectedMultiple.clear();
            q.numericResponse = null;

            showQuestion(currentQuestion);
        });

        submitButton.addActionListener(e -> finishQuiz(false));

        JPanel left = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 7, 0)
        );
        left.setOpaque(false);
        left.add(previousButton);
        left.add(nextButton);

        JPanel middle = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 7, 0)
        );
        middle.setOpaque(false);
        middle.add(reviewButton);
        middle.add(clearButton);

        JPanel right = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 0, 0)
        );
        right.setOpaque(false);
        right.add(submitButton);

        footer.add(left, BorderLayout.WEST);
        footer.add(middle, BorderLayout.CENTER);
        footer.add(right, BorderLayout.EAST);

        return footer;
    }

    private JButton createButton(
            String text,
            Color background,
            Color foreground
    ) {

        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 11));
        button.setForeground(foreground);
        button.setBackground(background);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);

        button.setCursor(Cursor.getPredefinedCursor(
                Cursor.HAND_CURSOR
        ));

        button.setBorder(new EmptyBorder(11, 13, 11, 13));

        return button;
    }

    // =====================================================
    // SCIENTIFIC CALCULATOR
    // =====================================================

    private void openCalculator() {

        if (!calculatorAllowed) {
            return;
        }

        JDialog dialog = new JDialog(
                this, "Scientific Calculator", true
        );

        dialog.setSize(390, 470);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(8, 8));

        JTextField display = new JTextField("0");
        display.setFont(new Font("Monospaced", Font.BOLD, 24));
        display.setHorizontalAlignment(SwingConstants.RIGHT);
        display.setEditable(false);
        display.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel keys = new JPanel(new GridLayout(6, 4, 6, 6));
        keys.setBorder(new EmptyBorder(8, 8, 8, 8));

        String[] labels = {
                "sin", "cos", "tan", "DEG/RAD",
                "log", "ln", "√", "x²",
                "7", "8", "9", "÷",
                "4", "5", "6", "×",
                "1", "2", "3", "-",
                "C", "0", ".", "+"
        };

        StringBuilder expression = new StringBuilder();

        for (String label : labels) {

            JButton button = new JButton(label);
            button.setFont(new Font("SansSerif", Font.BOLD, 13));

            button.addActionListener(e -> {

                try {

                    if (label.equals("C")) {

                        expression.setLength(0);
                        display.setText("0");

                    } else if (label.equals("DEG/RAD")) {

                        degreesMode = !degreesMode;

                        JOptionPane.showMessageDialog(
                                dialog,
                                degreesMode
                                        ? "Angle mode: Degrees"
                                        : "Angle mode: Radians"
                        );

                    } else if (label.equals("sin")
                            || label.equals("cos")
                            || label.equals("tan")
                            || label.equals("log")
                            || label.equals("ln")
                            || label.equals("√")
                            || label.equals("x²")) {

                        double value = expression.isEmpty()
                                ? Double.parseDouble(display.getText())
                                : Double.parseDouble(expression.toString());

                        double result;

                        switch (label) {
                            case "sin" -> result = Math.sin(
                                    degreesMode
                                            ? Math.toRadians(value) : value
                            );
                            case "cos" -> result = Math.cos(
                                    degreesMode
                                            ? Math.toRadians(value) : value
                            );
                            case "tan" -> result = Math.tan(
                                    degreesMode
                                            ? Math.toRadians(value) : value
                            );
                            case "log" -> result = Math.log10(value);
                            case "ln" -> result = Math.log(value);
                            case "√" -> result = Math.sqrt(value);
                            default -> result = value * value;
                        }

                        if (!Double.isFinite(result)) {
                            throw new ArithmeticException("Invalid result");
                        }

                        expression.setLength(0);
                        expression.append(result);
                        display.setText(formatNumber(result));

                    } else if (label.matches("[0-9.]")) {

                        expression.append(label);
                        display.setText(expression.toString());

                    } else {

                        if (!expression.isEmpty()) {
                            expression.append(" ").append(label).append(" ");
                            display.setText(expression.toString());
                        }
                    }

                } catch (Exception ex) {
                    display.setText("Invalid input");
                    expression.setLength(0);
                }
            });

            keys.add(button);
        }

        JButton pi = new JButton("π");
        pi.addActionListener(e -> {
            expression.append(Math.PI);
            display.setText(expression.toString());
        });

        JButton equals = new JButton("=");
        equals.addActionListener(e -> {

            try {

                double result = evaluateBasicExpression(
                        expression.toString()
                );

                if (!Double.isFinite(result)) {
                    throw new ArithmeticException("Invalid result");
                }

                expression.setLength(0);
                expression.append(result);
                display.setText(formatNumber(result));

            } catch (Exception ex) {
                display.setText("Invalid expression");
                expression.setLength(0);
            }
        });

        JPanel bottom = new JPanel(new GridLayout(1, 2, 6, 6));
        bottom.setBorder(new EmptyBorder(0, 8, 8, 8));
        bottom.add(pi);
        bottom.add(equals);

        dialog.add(display, BorderLayout.NORTH);
        dialog.add(keys, BorderLayout.CENTER);
        dialog.add(bottom, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }

    private double evaluateBasicExpression(String expression) {

        String cleaned = expression.trim();

        if (cleaned.isEmpty()) {
            return 0;
        }

        String[] parts = cleaned.split("\\s+");

        if (parts.length == 1) {
            return Double.parseDouble(parts[0]);
        }

        double result = Double.parseDouble(parts[0]);

        for (int i = 1; i + 1 < parts.length; i += 2) {

            String operator = parts[i];
            double value = Double.parseDouble(parts[i + 1]);

            switch (operator) {
                case "+" -> result += value;
                case "-" -> result -= value;
                case "×" -> result *= value;

                case "÷" -> {
                    if (value == 0) {
                        throw new ArithmeticException(
                                "Division by zero"
                        );
                    }
                    result /= value;
                }

                default -> throw new IllegalArgumentException(
                        "Unknown operator"
                );
            }
        }

        return result;
    }

    // =====================================================
    // TIMER
    // =====================================================

    private void startCountdown() {

        updateTimerLabel();

        countdownTimer = new javax.swing.Timer(1000, e -> {

            if (quizFinished) {
                countdownTimer.stop();
                return;
            }

            timeRemaining--;
            updateTimerLabel();

            if (timeRemaining <= 0) {
                countdownTimer.stop();
                finishQuiz(true);
            }
        });

        countdownTimer.start();
    }

    private void updateTimerLabel() {

        int minutes = Math.max(0, timeRemaining) / 60;
        int seconds = Math.max(0, timeRemaining) % 60;

        timerLabel.setText(
                String.format("%02d:%02d", minutes, seconds)
        );

        timerLabel.setForeground(
                timeRemaining <= 60
                        ? new Color(255, 130, 130)
                        : WHITE
        );
    }

    // =====================================================
    // SUBMISSION AND SCORING
    // =====================================================

    private void finishQuiz(boolean automatic) {

        if (quizFinished) {
            return;
        }

        saveCurrentAnswer();

        int unanswered = questions.size() - getAnsweredCount();

        if (!automatic) {

            String message =
                    "Submit this quiz?\n\n"
                            + "Questions: " + questions.size() + "\n"
                            + "Answered: " + getAnsweredCount() + "\n"
                            + "Unanswered: " + unanswered;

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    message,
                    "Confirm Submission",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.QUESTION_MESSAGE
            );

            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }

        ScoreSummary summary = calculateScore();

        if (!saveResult(summary)) {

            JOptionPane.showMessageDialog(
                    this,
                    "Result could not be saved. Please check the database.",
                    "Submission Error",
                    JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        quizFinished = true;

        if (countdownTimer != null) {
            countdownTimer.stop();
        }

        showResult(summary, automatic);
    }

    private ScoreSummary calculateScore() {

        double score = 0;
        double maxMarks = 0;

        int correctCount = 0;
        int wrongCount = 0;

        for (Question q : questions) {

            maxMarks += q.marks;

            if (!isAnswered(q)) {
                continue;
            }

            boolean correct = false;

            if ("NUMERICAL".equals(q.type)) {

                try {

                    if (q.numericAnswer != null) {

                        double answer = Double.parseDouble(
                                q.numericResponse.trim()
                        );

                        correct = Double.isFinite(answer)
                                && Math.abs(
                                        answer - q.numericAnswer
                                ) <= q.tolerance;
                    }

                } catch (NumberFormatException ignored) {
                    correct = false;
                }

            } else if ("MULTIPLE".equals(q.type)) {

                Set<String> expected = q.correctOptions;

                if (expected.isEmpty()
                        && !q.correctOption.isBlank()) {

                    expected = new HashSet<>(
                            Collections.singleton(q.correctOption)
                    );
                }

                correct = !expected.isEmpty()
                        && expected.equals(q.selectedMultiple);

            } else {

                correct = q.selectedSingle != null
                        && q.selectedSingle.equalsIgnoreCase(
                                q.correctOption
                        );
            }

            if (correct) {
                score += q.marks;
                correctCount++;
            } else {
                score -= q.negativeMarks;
                wrongCount++;
            }
        }

        double percentage = maxMarks > 0
                ? score * 100.0 / maxMarks
                : 0;

        return new ScoreSummary(
                score,
                maxMarks,
                percentage,
                correctCount,
                wrongCount
        );
    }

    /*
     * IMPORTANT:
     * The results.score column must be DECIMAL(10,2).
     * Save the actual decimal score instead of rounding it to int.
     */
    private boolean saveResult(ScoreSummary summary) {

        String sql = """
                INSERT INTO results
                    (user_id, quiz_id, score, total_questions, max_marks)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setInt(2, quizId);
            ps.setDouble(3, summary.score);
            ps.setInt(4, questions.size());
            ps.setDouble(5, summary.maxMarks);

            return ps.executeUpdate() == 1;

        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    private void showResult(
            ScoreSummary summary,
            boolean automatic
    ) {

        String performance;

        if (summary.percentage >= 80) {
            performance = "Excellent performance!";
        } else if (summary.percentage >= 60) {
            performance = "Good work!";
        } else if (summary.percentage >= 40) {
            performance = "Keep practising!";
        } else {
            performance = "Review the topics and try again.";
        }

        String message =
                (automatic
                        ? "Time is up! Quiz submitted automatically.\n\n"
                        : "Quiz submitted successfully!\n\n")
                        + "Marks: " + formatNumber(summary.score)
                        + " / " + formatNumber(summary.maxMarks)
                        + "\nPercentage: "
                        + String.format(
                                Locale.US, "%.1f%%",
                                summary.percentage
                        )
                        + "\nCorrect: " + summary.correctCount
                        + "\nWrong: " + summary.wrongCount
                        + "\nUnanswered: "
                        + (questions.size() - getAnsweredCount())
                        + "\n\n" + performance;

        JOptionPane.showMessageDialog(
                this,
                message,
                "Quiz Results",
                JOptionPane.INFORMATION_MESSAGE
        );

        dispose();
    }

    @Override
    public void dispose() {

        if (countdownTimer != null) {
            countdownTimer.stop();
        }

        super.dispose();
    }

    // =====================================================
    // DATA MODELS
    // =====================================================

    private static class Question {

        int id;
        String text;
        String[] options;

        String type = "SINGLE";
        String correctOption = "";

        Set<String> correctOptions = new HashSet<>();

        Double numericAnswer;
        double tolerance;
        double marks = 1;
        double negativeMarks;

        String selectedSingle;
        Set<String> selectedMultiple = new HashSet<>();

        String numericResponse;
        boolean markedForReview;
    }

    private static class ScoreSummary {

        final double score;
        final double maxMarks;
        final double percentage;
        final int correctCount;
        final int wrongCount;

        ScoreSummary(
                double score,
                double maxMarks,
                double percentage,
                int correctCount,
                int wrongCount
        ) {
            this.score = score;
            this.maxMarks = maxMarks;
            this.percentage = percentage;
            this.correctCount = correctCount;
            this.wrongCount = wrongCount;
        }
    }
}
package com.quiz;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.text.DecimalFormat;
import java.util.Base64;

public class Main extends JFrame {

    private static final Color NAVY = new Color(24, 39, 75);
    private static final Color BLUE = new Color(55, 100, 220);
    private static final Color BG = new Color(245, 247, 252);
    private static final Color WHITE = Color.WHITE;
    private static final Color TEXT = new Color(35, 45, 65);
    private static final Color MUTED = new Color(115, 125, 145);
    private static final Color GREEN = new Color(35, 155, 100);
    private static final Color PURPLE = new Color(150, 90, 210);
    private static final Color ORANGE = new Color(230, 140, 45);
    private static final Color BORDER = new Color(225, 230, 240);

    private static final int HASH_ITERATIONS = 210000;
    private static final int HASH_BITS = 256;

    private final DecimalFormat df = new DecimalFormat("0.0");

    public Main() {
        setTitle("QuizMaster | Quiz Management System");
        setSize(1050, 700);
        setMinimumSize(new Dimension(530, 450));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        showHome();
    }

    // =========================================================
    // COMMON UI HELPERS
    // =========================================================

    private JButton btn(String text, Color background, Color foreground) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(true);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(11, 16, 11, 16));
        return button;
    }

    private JPanel card() {
        JPanel panel = new JPanel();
        panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(20, 20, 20, 20)
        ));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        return panel;
    }

    private void styleField(JTextField field) {
        field.setFont(new Font("SansSerif", Font.PLAIN, 14));
        field.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));
        field.setPreferredSize(new Dimension(280, 39));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 39));
    }

    private void addFormField(
            JPanel parent,
            String label,
            JComponent field
    ) {
        JLabel title = new JLabel(label);
        title.setFont(new Font("SansSerif", Font.BOLD, 12));
        title.setForeground(TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 39));

        parent.add(title);
        parent.add(Box.createVerticalStrut(5));
        parent.add(field);
        parent.add(Box.createVerticalStrut(12));
    }

    private String value(String text) {
        return text == null ? "" : text;
    }

    private String emptyToNull(String text) {
        return text == null || text.trim().isEmpty()
                ? null : text.trim();
    }

    private void dbError(Component parent, String message, Exception ex) {
        ex.printStackTrace();

        String details = ex.getMessage();
        if (details == null || details.isBlank()) {
            details = ex.getClass().getSimpleName();
        }

        JOptionPane.showMessageDialog(
                parent,
                message + "\n\n" + details,
                "Application Error",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private JDialog createDialog(
            Component parent,
            String title,
            int width,
            int height
    ) {
        Window owner = parent == null
                ? this
                : SwingUtilities.getWindowAncestor(parent);

        JDialog dialog = new JDialog(
                owner,
                title,
                Dialog.ModalityType.APPLICATION_MODAL
        );

        dialog.setSize(width, height);
        dialog.setMinimumSize(new Dimension(width - 20, height - 20));
        dialog.setLocationRelativeTo(parent == null ? this : parent);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        return dialog;
    }

    // =========================================================
    // HOME SCREEN
    // =========================================================

    private void showHome() {
        getContentPane().removeAll();
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(WHITE);
        header.setBorder(new EmptyBorder(20, 32, 20, 32));

        JLabel brand = new JLabel(
                "<html><b style='font-size:24px'>QUIZMASTER</b>"
                        + "<br><span style='font-size:11px'>"
                        + "JAVA • SWING • MYSQL</span></html>"
        );

        brand.setForeground(NAVY);

        JButton exit = btn("Exit", WHITE, NAVY);
        exit.setBorder(new LineBorder(BORDER, 1, true));

        exit.addActionListener(e -> {
            int answer = JOptionPane.showConfirmDialog(
                    this,
                    "Are you sure you want to exit?",
                    "Exit QuizMaster",
                    JOptionPane.YES_NO_OPTION
            );

            if (answer == JOptionPane.YES_OPTION) {
                System.exit(0);
            }
        });

        header.add(brand, BorderLayout.WEST);
        header.add(exit, BorderLayout.EAST);

        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(BG);
        center.setBorder(new EmptyBorder(28, 35, 28, 35));

        JPanel content = new JPanel(new BorderLayout(0, 32));
        content.setBackground(WHITE);
        content.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(35, 35, 35, 35)
        ));

        JLabel heading = new JLabel(
                "<html><div style='text-align:center'>"
                        + "Test Your Knowledge.<br>"
                        + "<span style='color:#3764DC'>"
                        + "Track Your Progress.</span></div></html>",
                SwingConstants.CENTER
        );

        heading.setFont(new Font("SansSerif", Font.BOLD, 30));
        heading.setForeground(NAVY);

        JLabel subtitle = new JLabel(
                "Practice quizzes, evaluate your performance and improve.",
                SwingConstants.CENTER
        );

        subtitle.setForeground(MUTED);

        JPanel intro = new JPanel(new GridLayout(2, 1, 0, 10));
        intro.setOpaque(false);
        intro.add(heading);
        intro.add(subtitle);

        JPanel choices = new JPanel(new GridLayout(0, 2, 18, 16));
        choices.setOpaque(false);

        choices.add(loginCard(
                "STUDENT PORTAL",
                "Take quizzes, manage your profile and track your progress.",
                "Student Login",
                BLUE,
                "STUDENT"
        ));

        choices.add(loginCard(
                "ADMINISTRATION",
                "Manage quizzes, questions, students and results.",
                "Admin Login",
                NAVY,
                "ADMIN"
        ));

        content.add(intro, BorderLayout.NORTH);
        content.add(choices, BorderLayout.CENTER);

        center.add(content);

        JLabel footer = new JLabel(
                "JAVA-BASED QUIZ MANAGEMENT SYSTEM",
                SwingConstants.CENTER
        );

        footer.setOpaque(true);
        footer.setBackground(WHITE);
        footer.setForeground(MUTED);
        footer.setBorder(new EmptyBorder(15, 10, 15, 10));

        add(header, BorderLayout.NORTH);
        // Stack the two role cards on narrow desktop windows.
        JScrollPane portalScroll = new JScrollPane(center);
        portalScroll.setBorder(null);
        portalScroll.getVerticalScrollBar().setUnitIncrement(18);
        portalScroll.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent event) {
                int columns = portalScroll.getWidth() < 960 ? 1 : 2;
                GridLayout grid = (GridLayout) choices.getLayout();
                if (grid.getColumns() != columns) {
                    grid.setColumns(columns);
                    choices.invalidate();
                    content.invalidate();
                    center.revalidate();
                    portalScroll.revalidate();
                }
            }
        });
        add(portalScroll, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        revalidate();
        repaint();
    }

    private JPanel loginCard(
            String heading,
            String description,
            String buttonText,
            Color accent,
            String role
    ) {
        JPanel panel = card();

        JLabel title = new JLabel(heading);
        title.setFont(new Font("SansSerif", Font.BOLD, 17));
        title.setForeground(NAVY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel desc = new JLabel(
                "<html><div style='text-align:center;width:250px'>"
                        + description + "</div></html>"
        );

        desc.setForeground(MUTED);
        desc.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton login = btn(buttonText + "  →", accent, WHITE);
        login.setAlignmentX(Component.CENTER_ALIGNMENT);
        login.addActionListener(e -> showLogin(role));

        panel.add(Box.createVerticalGlue());
        panel.add(title);
        panel.add(Box.createVerticalStrut(15));
        panel.add(desc);
        panel.add(Box.createVerticalStrut(25));
        panel.add(login);
        panel.add(Box.createVerticalGlue());

        return panel;
    }

    // =========================================================
    // LOGIN
    // =========================================================

    private void showLogin(String role) {
        boolean student = "STUDENT".equals(role);

        JDialog dialog = createDialog(
                this,
                student ? "Student Login" : "Administrator Login",
                460,
                student ? 540 : 400
        );

        JPanel root = new JPanel(new BorderLayout(0, 20));
        root.setBackground(WHITE);
        root.setBorder(new EmptyBorder(28, 30, 25, 30));

        JLabel heading = new JLabel(
                student ? "Welcome Back!" : "Administrator Login"
        );

        heading.setFont(new Font("SansSerif", Font.BOLD, 25));
        heading.setForeground(NAVY);

        JLabel subtitle = new JLabel(
                student
                        ? "Sign in to continue your learning journey."
                        : "Sign in to manage your quiz platform."
        );

        subtitle.setForeground(MUTED);

        JPanel headingPanel = new JPanel();
        headingPanel.setOpaque(false);
        headingPanel.setLayout(new BoxLayout(headingPanel, BoxLayout.Y_AXIS));
        headingPanel.add(heading);
        headingPanel.add(Box.createVerticalStrut(7));
        headingPanel.add(subtitle);

        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();

        styleField(username);
        styleField(password);

        JPanel fields = new JPanel();
        fields.setOpaque(false);
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));

        addFormField(fields, "Username", username);
        addFormField(fields, "Password", password);

        JCheckBox showPassword = new JCheckBox("Show password");
        showPassword.setOpaque(false);

        char defaultEcho = password.getEchoChar();

        showPassword.addActionListener(e ->
                password.setEchoChar(
                        showPassword.isSelected() ? (char) 0 : defaultEcho
                )
        );

        fields.add(showPassword);

        JButton signIn = btn("Sign In", BLUE, WHITE);
        JButton cancel = btn("Cancel", WHITE, NAVY);
        cancel.setBorder(new LineBorder(BORDER, 1, true));

        JPanel buttons = new JPanel(new GridLayout(1, 2, 10, 0));
        buttons.setOpaque(false);
        buttons.add(signIn);
        buttons.add(cancel);

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
        footer.add(buttons);

        if (student) {
            JButton register = btn(
                    "Create Student Account", WHITE, BLUE
            );
            register.setBorder(new LineBorder(BORDER, 1, true));

            JButton forgotUsername = btn(
                    "Forgot Username?", WHITE, BLUE
            );
            forgotUsername.setBorderPainted(false);

            JButton forgotPassword = btn(
                    "Forgot Password?", WHITE, BLUE
            );
            forgotPassword.setBorderPainted(false);

            register.addActionListener(e -> showRegistration(dialog));
            forgotUsername.addActionListener(e -> recoverUsername(dialog));
            forgotPassword.addActionListener(e -> recoverPassword(dialog));

            footer.add(Box.createVerticalStrut(12));
            footer.add(register);
            footer.add(Box.createVerticalStrut(5));
            footer.add(forgotUsername);
            footer.add(forgotPassword);
        }

        signIn.addActionListener(e -> {
            String user = username.getText().trim();
            String pass = new String(password.getPassword());

            if (user.isEmpty() || pass.isEmpty()) {
                JOptionPane.showMessageDialog(
                        dialog,
                        "Please enter both username and password.",
                        "Missing Information",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            if (authenticate(user, pass, role, dialog)) {
                dialog.dispose();
            }
        });

        cancel.addActionListener(e -> dialog.dispose());
        password.addActionListener(e -> signIn.doClick());

        root.add(headingPanel, BorderLayout.NORTH);
        root.add(fields, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(signIn);
        dialog.setVisible(true);
    }

    // =========================================================
    // PASSWORD HASHING
    // =========================================================

    private String hashPassword(String password) throws Exception {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);

        PBEKeySpec spec = new PBEKeySpec(
                password.toCharArray(),
                salt,
                HASH_ITERATIONS,
                HASH_BITS
        );

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

            byte[] hash = factory.generateSecret(spec).getEncoded();

            return "PBKDF2$" + HASH_ITERATIONS + "$"
                    + Base64.getEncoder().encodeToString(salt) + "$"
                    + Base64.getEncoder().encodeToString(hash);

        } finally {
            spec.clearPassword();
        }
    }

    private boolean passwordMatches(
            String supplied,
            String stored
    ) throws Exception {

        if (stored == null) {
            return false;
        }

        // Support accounts created by the earlier version.
        if (!stored.startsWith("PBKDF2$")) {
            return MessageDigest.isEqual(
                    supplied.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    stored.getBytes(java.nio.charset.StandardCharsets.UTF_8)
            );
        }

        String[] parts = stored.split("\\$");

        if (parts.length != 4) {
            return false;
        }

        int iterations = Integer.parseInt(parts[1]);
        byte[] salt = Base64.getDecoder().decode(parts[2]);
        byte[] expected = Base64.getDecoder().decode(parts[3]);

        PBEKeySpec spec = new PBEKeySpec(
                supplied.toCharArray(),
                salt,
                iterations,
                expected.length * 8
        );

        try {
            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

            byte[] actual = factory.generateSecret(spec).getEncoded();

            return MessageDigest.isEqual(actual, expected);

        } finally {
            spec.clearPassword();
        }
    }

    // =========================================================
    // AUTHENTICATION
    // =========================================================

    private boolean authenticate(
            String username,
            String password,
            String role,
            Component parent
    ) {
        String sql = """
                SELECT id, username, password_hash, role
                FROM users
                WHERE username = ? AND role = ?
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);
            statement.setString(2, role);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    JOptionPane.showMessageDialog(
                            parent,
                            "Invalid username, password or login type.",
                            "Login Failed",
                            JOptionPane.ERROR_MESSAGE
                    );
                    return false;
                }

                int userId = result.getInt("id");
                String storedPassword = result.getString("password_hash");
                String loggedInUsername = result.getString("username");

                if (!passwordMatches(password, storedPassword)) {
                    JOptionPane.showMessageDialog(
                            parent,
                            "Invalid username or password.",
                            "Login Failed",
                            JOptionPane.ERROR_MESSAGE
                    );
                    return false;
                }

                /*
                 * Upgrade legacy plaintext passwords after successful login.
                 */
                if (storedPassword != null
                        && !storedPassword.startsWith("PBKDF2$")) {

                    try {
                        String newHash = hashPassword(password);

                        try (PreparedStatement update =
                                     connection.prepareStatement(
                                             "UPDATE users SET password_hash=? WHERE id=?")) {

                            update.setString(1, newHash);
                            update.setInt(2, userId);
                            update.executeUpdate();
                        }

                    } catch (Exception hashError) {
                        dbError(
                                parent,
                                "Could not upgrade password storage",
                                hashError
                        );
                        return false;
                    }
                }

                if ("ADMIN".equals(role)) {
                    openAdminDashboard(loggedInUsername);
                } else {
                    showStudentDashboard(userId, loggedInUsername);
                }

                return true;
            }

        } catch (Exception ex) {
            dbError(parent, "Login failed", ex);
            return false;
        }
    }

    private void openAdminDashboard(String username) {
        setVisible(false);

        AdminDashboard dashboard = new AdminDashboard(username);
        dashboard.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        dashboard.setLocationRelativeTo(this);

        dashboard.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosed(java.awt.event.WindowEvent event) {
                Main.this.setVisible(true);
                Main.this.toFront();
            }
        });

        dashboard.setVisible(true);
    }

    // =========================================================
    // STUDENT REGISTRATION
    // =========================================================

    private void showRegistration(Component parent) {
        JDialog dialog = createDialog(
                parent,
                "Create Student Account",
                470,
                640
        );

        JPanel root = new JPanel();
        root.setBackground(WHITE);
        root.setBorder(new EmptyBorder(25, 28, 25, 28));
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Create Your Account");
        heading.setFont(new Font("SansSerif", Font.BOLD, 23));
        heading.setForeground(NAVY);

        JLabel subtitle = new JLabel(
                "Enter your details to register as a student."
        );
        subtitle.setForeground(MUTED);

        JTextField fullName = new JTextField();
        JTextField username = new JTextField();
        JTextField email = new JTextField();
        JTextField mobile = new JTextField();
        JPasswordField password = new JPasswordField();
        JPasswordField confirmPassword = new JPasswordField();

        styleField(fullName);
        styleField(username);
        styleField(email);
        styleField(mobile);
        styleField(password);
        styleField(confirmPassword);

        root.add(heading);
        root.add(Box.createVerticalStrut(5));
        root.add(subtitle);
        root.add(Box.createVerticalStrut(20));

        addFormField(root, "Full Name", fullName);
        addFormField(root, "Username", username);
        addFormField(root, "Email Address", email);
        addFormField(root, "Mobile Number", mobile);
        addFormField(root, "Password (minimum 8 characters)", password);
        addFormField(root, "Confirm Password", confirmPassword);

        JCheckBox show = new JCheckBox("Show passwords");
        show.setOpaque(false);

        char passwordEcho = password.getEchoChar();
        char confirmEcho = confirmPassword.getEchoChar();

        show.addActionListener(e -> {
            password.setEchoChar(
                    show.isSelected() ? (char) 0 : passwordEcho
            );
            confirmPassword.setEchoChar(
                    show.isSelected() ? (char) 0 : confirmEcho
            );
        });

        root.add(show);
        root.add(Box.createVerticalStrut(12));

        JButton create = btn("Create Account", BLUE, WHITE);
        JButton cancel = btn("Cancel", WHITE, NAVY);
        cancel.setBorder(new LineBorder(BORDER, 1, true));

        JPanel actions = new JPanel(new GridLayout(1, 2, 10, 0));
        actions.setOpaque(false);
        actions.add(create);
        actions.add(cancel);

        root.add(actions);

        create.addActionListener(e -> {
            String name = fullName.getText().trim();
            String user = username.getText().trim();
            String mail = email.getText().trim();
            String phone = mobile.getText().trim();

            String pass = new String(password.getPassword());
            String confirm = new String(confirmPassword.getPassword());

            if (name.isEmpty() || user.isEmpty() || mail.isEmpty()
                    || phone.isEmpty() || pass.isEmpty() || confirm.isEmpty()) {

                JOptionPane.showMessageDialog(
                        dialog, "Please complete every field."
                );
                return;
            }

            if (name.length() > 150 || user.length() > 50
                    || mail.length() > 254 || phone.length() > 20) {
                JOptionPane.showMessageDialog(
                        dialog, "One or more fields exceed the allowed length."
                );
                return;
            }

            if (!mail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                JOptionPane.showMessageDialog(
                        dialog, "Enter a valid email address."
                );
                return;
            }

            if (!phone.matches("[0-9+() -]{7,20}")) {
                JOptionPane.showMessageDialog(
                        dialog, "Enter a valid mobile number."
                );
                return;
            }

            if (!user.matches("[A-Za-z0-9_.-]{3,50}")) {
                JOptionPane.showMessageDialog(
                        dialog,
                        "Username must be 3-50 characters and contain only letters, numbers, ., _ or -."
                );
                return;
            }

            if (pass.length() < 8) {
                JOptionPane.showMessageDialog(
                        dialog, "Password must contain at least 8 characters."
                );
                return;
            }

            if (!pass.equals(confirm)) {
                JOptionPane.showMessageDialog(
                        dialog, "Passwords do not match."
                );
                return;
            }

            try (Connection connection = DBConnection.getConnection()) {
                connection.setAutoCommit(false);

                try {
                    String checkSql = """
                            SELECT id FROM users
                            WHERE username = ? OR email = ? OR mobile = ?
                            FOR UPDATE
                            """;

                    try (PreparedStatement check =
                                 connection.prepareStatement(checkSql)) {

                        check.setString(1, user);
                        check.setString(2, mail);
                        check.setString(3, phone);

                        try (ResultSet result = check.executeQuery()) {
                            if (result.next()) {
                                connection.rollback();

                                JOptionPane.showMessageDialog(
                                        dialog,
                                        "Username, email or mobile is already registered.",
                                        "Duplicate Account",
                                        JOptionPane.WARNING_MESSAGE
                                );
                                return;
                            }
                        }
                    }

                    String hash = hashPassword(pass);

                    String insertSql = """
                            INSERT INTO users
                            (username, password_hash, role,
                             full_name, email, mobile)
                            VALUES (?, ?, 'STUDENT', ?, ?, ?)
                            """;

                    try (PreparedStatement insert =
                                 connection.prepareStatement(insertSql)) {

                        insert.setString(1, user);
                        insert.setString(2, hash);
                        insert.setString(3, name);
                        insert.setString(4, mail);
                        insert.setString(5, phone);

                        insert.executeUpdate();
                    }

                    connection.commit();

                    JOptionPane.showMessageDialog(
                            dialog,
                            "Your student account has been created.\n"
                                    + "You can now sign in with your username and password.",
                            "Registration Successful",
                            JOptionPane.INFORMATION_MESSAGE
                    );

                    dialog.dispose();

                } catch (Exception ex) {
                    connection.rollback();
                    throw ex;

                } finally {
                    connection.setAutoCommit(true);
                }

            } catch (Exception ex) {
                dbError(dialog, "Could not create account", ex);
            }
        });

        cancel.addActionListener(e -> dialog.dispose());

        dialog.setContentPane(new JScrollPane(root));
        dialog.setVisible(true);
    }

    // =========================================================
    // FORGOT USERNAME
    // =========================================================

    private void recoverUsername(Component parent) {
        JDialog dialog = createDialog(
                parent,
                "Recover Username",
                440,
                300
        );

        JPanel panel = new JPanel();
        panel.setBackground(WHITE);
        panel.setBorder(new EmptyBorder(25, 28, 25, 28));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Forgot Username?");
        heading.setFont(new Font("SansSerif", Font.BOLD, 22));
        heading.setForeground(NAVY);

        JLabel description = new JLabel(
                "<html>Enter your registered email or mobile number. "
                        + "For privacy, account details must only be "
                        + "disclosed after contact verification.</html>"
        );
        description.setForeground(MUTED);

        JTextField contact = new JTextField();
        styleField(contact);

        JButton continueButton = btn("Continue", BLUE, WHITE);
        JButton cancel = btn("Cancel", WHITE, NAVY);
        cancel.setBorder(new LineBorder(BORDER, 1, true));

        panel.add(heading);
        panel.add(Box.createVerticalStrut(12));
        panel.add(description);
        panel.add(Box.createVerticalStrut(18));
        addFormField(panel, "Registered Email or Mobile", contact);

        JPanel actions = new JPanel(new GridLayout(1, 2, 10, 0));
        actions.setOpaque(false);
        actions.add(continueButton);
        actions.add(cancel);
        panel.add(actions);

        continueButton.addActionListener(e -> {
            String input = contact.getText().trim();

            if (input.isEmpty()) {
                JOptionPane.showMessageDialog(
                        dialog, "Enter your registered email or mobile number."
                );
                return;
            }

            JOptionPane.showMessageDialog(
                    dialog,
                    "Account recovery is not activated yet.\n\n"
                            + "To protect your account, the username will "
                            + "not be displayed until email or SMS ownership "
                            + "has been verified.\n\n"
                            + "Configure an email/SMS verification service "
                            + "to complete this feature.",
                    "Verification Required",
                    JOptionPane.INFORMATION_MESSAGE
            );
        });

        cancel.addActionListener(e -> dialog.dispose());

        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }

    // =========================================================
    // FORGOT PASSWORD
    // =========================================================

    private void recoverPassword(Component parent) {
        JDialog dialog = createDialog(
                parent,
                "Password Recovery",
                450,
                340
        );

        JPanel panel = new JPanel();
        panel.setBackground(WHITE);
        panel.setBorder(new EmptyBorder(25, 28, 25, 28));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Reset Your Password");
        heading.setFont(new Font("SansSerif", Font.BOLD, 22));
        heading.setForeground(NAVY);

        JLabel subtitle = new JLabel(
                "<html>Choose a recovery method. Your contact details "
                        + "must be verified before a password can be reset.</html>"
        );
        subtitle.setForeground(MUTED);

        JRadioButton emailOption = new JRadioButton("Registered Email");
        JRadioButton mobileOption = new JRadioButton("Registered Mobile Number");

        emailOption.setOpaque(false);
        mobileOption.setOpaque(false);
        emailOption.setSelected(true);

        ButtonGroup group = new ButtonGroup();
        group.add(emailOption);
        group.add(mobileOption);

        JTextField contact = new JTextField();
        styleField(contact);

        JButton continueButton = btn("Continue", BLUE, WHITE);
        JButton cancel = btn("Cancel", WHITE, NAVY);
        cancel.setBorder(new LineBorder(BORDER, 1, true));

        panel.add(heading);
        panel.add(Box.createVerticalStrut(10));
        panel.add(subtitle);
        panel.add(Box.createVerticalStrut(15));
        panel.add(emailOption);
        panel.add(mobileOption);
        panel.add(Box.createVerticalStrut(12));
        addFormField(panel, "Registered Contact", contact);

        JPanel actions = new JPanel(new GridLayout(1, 2, 10, 0));
        actions.setOpaque(false);
        actions.add(continueButton);
        actions.add(cancel);
        panel.add(actions);

        continueButton.addActionListener(e -> {
            String input = contact.getText().trim();

            if (input.isEmpty()) {
                JOptionPane.showMessageDialog(
                        dialog, "Enter your registered contact detail."
                );
                return;
            }

            if (emailOption.isSelected()
                    && !input.matches(
                            "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                JOptionPane.showMessageDialog(
                        dialog, "Enter a valid email address."
                );
                return;
            }

            if (mobileOption.isSelected()
                    && !input.matches("[0-9+() -]{7,20}")) {
                JOptionPane.showMessageDialog(
                        dialog, "Enter a valid mobile number."
                );
                return;
            }

            JOptionPane.showMessageDialog(
                    dialog,
                    "Password reset has not been activated yet.\n\n"
                            + "A real email/SMS verification service is "
                            + "required before a reset can be completed.\n"
                            + "No password has been changed.",
                    "Verification Required",
                    JOptionPane.INFORMATION_MESSAGE
            );
        });

        cancel.addActionListener(e -> dialog.dispose());

        dialog.setContentPane(panel);
        dialog.setVisible(true);
    }

    // =========================================================
    // STUDENT DASHBOARD
    // =========================================================

    private void showStudentDashboard(int userId, String username) {
        JFrame frame = new JFrame("QuizMaster | Student Dashboard");

        frame.setSize(1100, 740);
        frame.setMinimumSize(new Dimension(900, 650));
        frame.setLocationRelativeTo(this);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(BG);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(NAVY);
        header.setBorder(new EmptyBorder(22, 28, 22, 28));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Student Dashboard");
        heading.setFont(new Font("SansSerif", Font.BOLD, 24));
        heading.setForeground(WHITE);

        JLabel welcome = new JLabel("Welcome back, " + username + "!");
        welcome.setForeground(new Color(210, 220, 240));

        titles.add(heading);
        titles.add(Box.createVerticalStrut(6));
        titles.add(welcome);

        JPanel topButtons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 8, 0)
        );
        topButtons.setOpaque(false);

        JButton profile = btn("My Profile", WHITE, NAVY);
        JButton logout = btn("Logout", WHITE, NAVY);

        profile.setBorder(new LineBorder(BORDER, 1, true));
        logout.setBorder(new LineBorder(BORDER, 1, true));

        profile.addActionListener(e -> showProfile(userId, frame));

        logout.addActionListener(e -> {
            frame.dispose();
            setVisible(true);
            toFront();
        });

        topButtons.add(profile);
        topButtons.add(logout);

        header.add(titles, BorderLayout.WEST);
        header.add(topButtons, BorderLayout.EAST);

        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setBackground(BG);
        body.setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);

        stats.add(statCard("QUIZ ATTEMPTS", "0", BLUE));
        stats.add(statCard("AVERAGE SCORE", "0%", GREEN));
        stats.add(statCard("BEST SCORE", "0%", PURPLE));
        stats.add(statCard("WEIGHTED SCORE", "0%", ORANGE));

        loadStats(userId, stats);

        JPanel actions = new JPanel(new GridLayout(1, 3, 15, 0));
        actions.setOpaque(false);

        actions.add(actionCard(
                "Take a Quiz",
                "Browse active quizzes and start a quiz.",
                "Browse Quizzes",
                BLUE,
                () -> showAvailableQuizzes(userId, frame)
        ));

        actions.add(actionCard(
                "My Results",
                "Review scores and previous attempts.",
                "View Results",
                GREEN,
                () -> showStudentResults(userId, frame)
        ));

        actions.add(actionCard(
                "Progress Dashboard",
                "Review your summary and recent attempts.",
                "View Progress",
                PURPLE,
                () -> showProgressDetails(userId, frame)
        ));

        JPanel top = new JPanel(new BorderLayout(0, 15));
        top.setOpaque(false);

        JLabel label = new JLabel("YOUR LEARNING SPACE");
        label.setForeground(MUTED);
        label.setFont(new Font("SansSerif", Font.BOLD, 12));

        JButton refresh = btn("Refresh Progress", BLUE, WHITE);
        refresh.addActionListener(e -> loadStats(userId, stats));

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(label, BorderLayout.WEST);
        row.add(refresh, BorderLayout.EAST);

        top.add(row, BorderLayout.NORTH);
        top.add(stats, BorderLayout.CENTER);

        body.add(top, BorderLayout.NORTH);
        body.add(actions, BorderLayout.CENTER);

        JLabel tip = new JLabel(
                "Tip: Review previous attempts and keep practising.",
                SwingConstants.CENTER
        );

        tip.setOpaque(true);
        tip.setBackground(WHITE);
        tip.setForeground(MUTED);
        tip.setBorder(new EmptyBorder(12, 10, 12, 10));

        body.add(tip, BorderLayout.SOUTH);

        JLabel footer = new JLabel("JAVA • SWING • JDBC • MYSQL");
        footer.setOpaque(true);
        footer.setBackground(WHITE);
        footer.setForeground(MUTED);
        footer.setBorder(new EmptyBorder(12, 28, 12, 28));

        frame.add(header, BorderLayout.NORTH);
        frame.add(body, BorderLayout.CENTER);
        frame.add(footer, BorderLayout.SOUTH);

        frame.setVisible(true);
    }

    private JPanel statCard(String name, String initial, Color accent) {
        JPanel panel = card();

        JLabel title = new JLabel(name);
        title.setFont(new Font("SansSerif", Font.BOLD, 10));
        title.setForeground(MUTED);

        JLabel val = new JLabel(initial);
        val.setName("statValue");
        val.setFont(new Font("SansSerif", Font.BOLD, 25));
        val.setForeground(accent);

        panel.add(title);
        panel.add(Box.createVerticalStrut(8));
        panel.add(val);

        return panel;
    }

    private JPanel actionCard(
            String title,
            String description,
            String actionText,
            Color color,
            Runnable action
    ) {
        JPanel panel = card();

        JLabel heading = new JLabel(title);
        heading.setFont(new Font("SansSerif", Font.BOLD, 19));
        heading.setForeground(NAVY);

        JLabel desc = new JLabel(
                "<html><div style='width:220px'>"
                        + description + "</div></html>"
        );
        desc.setForeground(MUTED);

        JButton button = btn(actionText + "  →", color, WHITE);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.addActionListener(e -> action.run());

        panel.add(heading);
        panel.add(Box.createVerticalStrut(12));
        panel.add(desc);
        panel.add(Box.createVerticalGlue());
        panel.add(Box.createVerticalStrut(20));
        panel.add(button);

        return panel;
    }

    // =========================================================
    // STUDENT STATISTICS
    // =========================================================

    private void loadStats(int userId, JPanel cards) {
        String sql = """
                SELECT COUNT(*) AS attempts,
                       COALESCE(
                           AVG(CASE WHEN COALESCE(max_marks, total_questions) > 0
                               THEN score * 100.0 / COALESCE(max_marks, total_questions) END), 0
                       ) AS avg_pct,
                       COALESCE(
                           MAX(CASE WHEN COALESCE(max_marks, total_questions) > 0
                               THEN score * 100.0 / COALESCE(max_marks, total_questions) END), 0
                       ) AS best_pct,
                       COALESCE(
                           SUM(score) * 100.0 /
                           NULLIF(SUM(COALESCE(max_marks, total_questions)), 0), 0
                       ) AS accuracy
                FROM results
                WHERE user_id = ?
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    setStat(cards, 0,
                            String.valueOf(result.getInt("attempts")));
                    setStat(cards, 1,
                            df.format(result.getDouble("avg_pct")) + "%");
                    setStat(cards, 2,
                            df.format(result.getDouble("best_pct")) + "%");
                    setStat(cards, 3,
                            df.format(result.getDouble("accuracy")) + "%");
                }
            }

        } catch (SQLException ex) {
            dbError(cards, "Could not load progress", ex);
        }
    }

    private void setStat(JPanel cards, int index, String value) {
        if (index >= cards.getComponentCount()) {
            return;
        }

        JPanel panel = (JPanel) cards.getComponent(index);

        for (Component component : panel.getComponents()) {
            if (component instanceof JLabel label
                    && "statValue".equals(label.getName())) {
                label.setText(value);
                return;
            }
        }
    }

    // =========================================================
    // STUDENT PROFILE
    // =========================================================

    private void showProfile(int userId, Component parent) {
        String query = """
                SELECT username, full_name, email, mobile, profile_picture
                FROM users
                WHERE id = ?
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {

            statement.setInt(1, userId);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    JOptionPane.showMessageDialog(parent, "Profile not found.");
                    return;
                }

                JTextField username = new JTextField(
                        value(result.getString("username")), 22
                );
                username.setEditable(false);

                JTextField name = new JTextField(
                        value(result.getString("full_name")), 22
                );
                JTextField email = new JTextField(
                        value(result.getString("email")), 22
                );
                JTextField mobile = new JTextField(
                        value(result.getString("mobile")), 22
                );

                JTextField picturePath = new JTextField(
                        value(result.getString("profile_picture")), 22
                );
                picturePath.setEditable(false);

                JLabel picture = new JLabel(
                        "No profile picture", SwingConstants.CENTER
                );
                picture.setPreferredSize(new Dimension(125, 125));
                picture.setBorder(new LineBorder(BORDER, 1, true));

                showImage(picture, picturePath.getText());

                JButton choose = btn("Choose Picture", BLUE, WHITE);

                choose.addActionListener(e -> {
                    JFileChooser chooser = new JFileChooser();

                    chooser.setFileFilter(
                            new javax.swing.filechooser.FileNameExtensionFilter(
                                    "Image files", "png", "jpg", "jpeg", "gif"
                            )
                    );

                    if (chooser.showOpenDialog(parent)
                            == JFileChooser.APPROVE_OPTION) {

                        picturePath.setText(
                                chooser.getSelectedFile().getAbsolutePath()
                        );

                        showImage(picture, picturePath.getText());
                    }
                });

                JPanel photo = new JPanel(new BorderLayout(5, 5));
                photo.setOpaque(false);
                photo.add(picture, BorderLayout.CENTER);
                photo.add(choose, BorderLayout.SOUTH);

                JPanel fields = new JPanel(new GridLayout(0, 2, 8, 10));
                fields.setBackground(WHITE);

                fields.add(new JLabel("Username"));
                fields.add(username);
                fields.add(new JLabel("Full name"));
                fields.add(name);
                fields.add(new JLabel("Email"));
                fields.add(email);
                fields.add(new JLabel("Mobile"));
                fields.add(mobile);
                fields.add(new JLabel("Picture path"));
                fields.add(picturePath);

                JPanel panel = new JPanel(new BorderLayout(15, 10));
                panel.setBackground(WHITE);
                panel.setBorder(new EmptyBorder(12, 12, 12, 12));
                panel.add(photo, BorderLayout.WEST);
                panel.add(fields, BorderLayout.CENTER);
                panel.setPreferredSize(new Dimension(660, 285));

                int choice = JOptionPane.showConfirmDialog(
                        parent, panel, "My Profile",
                        JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.PLAIN_MESSAGE
                );

                if (choice != JOptionPane.OK_OPTION) {
                    return;
                }

                String emailValue = email.getText().trim();
                String mobileValue = mobile.getText().trim();

                if (!emailValue.isEmpty()
                        && !emailValue.matches(
                                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

                    JOptionPane.showMessageDialog(
                            parent, "Enter a valid email address."
                    );
                    return;
                }

                if (!mobileValue.isEmpty()
                        && !mobileValue.matches("[0-9+() -]{7,20}")) {

                    JOptionPane.showMessageDialog(
                            parent, "Enter a valid mobile number."
                    );
                    return;
                }

                String update = """
                        UPDATE users
                        SET full_name = ?, email = ?, mobile = ?,
                            profile_picture = ?
                        WHERE id = ?
                        """;

                try (PreparedStatement updateStatement =
                             connection.prepareStatement(update)) {

                    updateStatement.setString(1, emptyToNull(name.getText()));
                    updateStatement.setString(2, emptyToNull(emailValue));
                    updateStatement.setString(3, emptyToNull(mobileValue));
                    updateStatement.setString(
                            4, emptyToNull(picturePath.getText())
                    );
                    updateStatement.setInt(5, userId);

                    updateStatement.executeUpdate();

                    JOptionPane.showMessageDialog(
                            parent, "Profile updated successfully."
                    );
                }
            }

        } catch (SQLException ex) {
            dbError(parent, "Could not open or save profile", ex);
        }
    }

    private void showImage(JLabel label, String path) {
        label.setIcon(null);

        if (path == null || path.isBlank()) {
            label.setText("No profile picture");
            return;
        }

        File file = new File(path);

        if (!file.isFile()) {
            label.setText("Image not found");
            return;
        }

        ImageIcon original = new ImageIcon(path);
        Image scaled = original.getImage().getScaledInstance(
                125, 125, Image.SCALE_SMOOTH
        );

        label.setText("");
        label.setIcon(new ImageIcon(scaled));
    }

    // =========================================================
    // AVAILABLE QUIZZES
    // =========================================================

    private void showAvailableQuizzes(int userId, Component parent) {
        JDialog dialog = createDialog(
                parent,
                "Available Quizzes",
                800,
                500
        );

        dialog.setLayout(new BorderLayout(12, 12));

        JLabel heading = new JLabel("Available Quizzes");
        heading.setFont(new Font("SansSerif", Font.BOLD, 23));
        heading.setBorder(new EmptyBorder(15, 18, 8, 18));
        dialog.add(heading, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(
                new Object[]{
                        "ID", "Quiz Title", "Duration (min)",
                        "Questions", "Access Code"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(model);
        table.setRowHeight(30);

        String sql = """
                SELECT q.id, q.title, q.duration_minutes,
                       COUNT(ques.id) AS question_count,
                       q.requires_access_code
                FROM quizzes q
                LEFT JOIN questions ques ON q.id = ques.quiz_id
                WHERE COALESCE(q.is_archived, 0) = 0
                GROUP BY q.id, q.title, q.duration_minutes,
                         q.requires_access_code
                ORDER BY q.id DESC
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                model.addRow(new Object[]{
                        result.getInt("id"),
                        result.getString("title"),
                        result.getInt("duration_minutes"),
                        result.getInt("question_count"),
                        result.getBoolean("requires_access_code")
                                ? "Required" : "Not required"
                });
            }

        } catch (SQLException ex) {
            dbError(dialog, "Could not load quizzes", ex);
            dialog.dispose();
            return;
        }

        dialog.add(new JScrollPane(table), BorderLayout.CENTER);

        JButton start = btn("Start Selected Quiz", BLUE, WHITE);
        JButton close = btn("Close", NAVY, WHITE);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        bottom.add(close);
        bottom.add(start);
        dialog.add(bottom, BorderLayout.SOUTH);

        start.addActionListener(e -> {
            int selected = table.getSelectedRow();

            if (selected < 0) {
                JOptionPane.showMessageDialog(
                        dialog, "Select a quiz first."
                );
                return;
            }

            int row = table.convertRowIndexToModel(selected);
            int quizId = ((Number) model.getValueAt(row, 0)).intValue();
            String title = String.valueOf(model.getValueAt(row, 1));

            boolean codeRequired = "Required".equals(
                    String.valueOf(model.getValueAt(row, 4))
            );

            dialog.dispose();

            if (codeRequired) {
                verifyAccessCodeAndStartQuiz(
                        quizId, title, userId, parent
                );
            } else {
                startQuiz(userId, quizId, parent);
            }
        });

        close.addActionListener(e -> dialog.dispose());

        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(
                    dialog, "No active quizzes are available."
            );
        }

        dialog.setVisible(true);
    }

    // =========================================================
    // QUIZ ACCESS CODE
    // =========================================================

    private void verifyAccessCodeAndStartQuiz(
            int quizId,
            String quizTitle,
            int userId,
            Component parent
    ) {
        if (!isQuizActive(quizId, parent)) {
            return;
        }

        JPasswordField field = new JPasswordField(18);

        int choice = JOptionPane.showConfirmDialog(
                parent,
                new Object[]{
                        "Enter the access code for:",
                        quizTitle,
                        field
                },
                "Quiz Access Code",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        String entered = new String(field.getPassword()).trim();

        if (entered.isEmpty()) {
            JOptionPane.showMessageDialog(
                    parent, "Enter the access code."
            );
            return;
        }

        String sql = """
                SELECT access_code, requires_access_code,
                       COALESCE(is_archived, 0) AS archived
                FROM quizzes
                WHERE id = ?
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, quizId);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    JOptionPane.showMessageDialog(parent, "Quiz not found.");
                    return;
                }

                if (result.getInt("archived") == 1) {
                    JOptionPane.showMessageDialog(
                            parent, "This quiz has been archived."
                    );
                    return;
                }

                if (!result.getBoolean("requires_access_code")) {
                    startQuiz(userId, quizId, parent);
                    return;
                }

                String actual = result.getString("access_code");

                if (actual != null && actual.equals(entered)) {
                    startQuiz(userId, quizId, parent);
                } else {
                    JOptionPane.showMessageDialog(
                            parent,
                            "Incorrect access code.",
                            "Access Denied",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }

        } catch (SQLException ex) {
            dbError(parent, "Could not verify access code", ex);
        }
    }

    private boolean isQuizActive(int quizId, Component parent) {
        String sql = """
                SELECT COUNT(*)
                FROM quizzes
                WHERE id = ?
                  AND COALESCE(is_archived, 0) = 0
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, quizId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getInt(1) > 0;
            }

        } catch (SQLException ex) {
            dbError(parent, "Could not check quiz status", ex);
            return false;
        }
    }

    private void startQuiz(int userId, int quizId, Component parent) {
        if (!isQuizActive(quizId, parent)) {
            JOptionPane.showMessageDialog(
                    parent, "This quiz is no longer available."
            );
            return;
        }

        try {
            QuizFrame quizFrame = new QuizFrame(userId, quizId);
            quizFrame.setLocationRelativeTo(parent);

        } catch (Exception ex) {
            dbError(parent, "Could not open quiz", ex);
        }
    }

    // =========================================================
    // STUDENT RESULTS
    // =========================================================

    private void showStudentResults(int userId, Component parent) {
        JDialog dialog = createDialog(
                parent,
                "My Quiz Results",
                800,
                450
        );

        dialog.setLayout(new BorderLayout(10, 10));

        JLabel heading = new JLabel("My Quiz Results");
        heading.setFont(new Font("SansSerif", Font.BOLD, 23));
        heading.setBorder(new EmptyBorder(16, 18, 8, 18));
        dialog.add(heading, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(
                new Object[]{
                        "Quiz", "Score", "Maximum Marks",
                        "Percentage", "Attempted At"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(model);
        table.setRowHeight(30);

        String sql = """
                SELECT q.title, r.score, COALESCE(r.max_marks, r.total_questions) AS possible_marks, r.attempted_at
                FROM results r
                LEFT JOIN quizzes q ON q.id = r.quiz_id
                WHERE r.user_id = ?
                ORDER BY r.attempted_at DESC
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    double score = result.getDouble("score");
                    double total = result.getDouble("possible_marks");

                    String title = result.getString("title");
                    if (title == null) {
                        title = "Deleted Quiz";
                    }

                    model.addRow(new Object[]{
                            title,
                            score,
                            total,
                            total > 0
                                    ? String.format(
                                            "%.1f%%",
                                            score * 100.0 / total
                                    )
                                    : "N/A",
                            result.getTimestamp("attempted_at")
                    });
                }
            }

        } catch (SQLException ex) {
            dbError(dialog, "Could not load results", ex);
            dialog.dispose();
            return;
        }

        dialog.add(new JScrollPane(table), BorderLayout.CENTER);

        JButton close = btn("Close", BLUE, WHITE);
        close.addActionListener(e -> dialog.dispose());

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(close);
        dialog.add(bottom, BorderLayout.SOUTH);

        dialog.setVisible(true);

        if (model.getRowCount() == 0 && dialog.isDisplayable()) {
            JOptionPane.showMessageDialog(
                    dialog, "You have not attempted any quizzes yet."
            );
        }
    }

    // =========================================================
    // PROGRESS DASHBOARD
    // =========================================================

    private void showProgressDetails(int userId, Component parent) {
        String summarySql = """
                SELECT COUNT(*) AS attempts,
                       COALESCE(
                           AVG(CASE WHEN COALESCE(max_marks, total_questions) > 0
                               THEN score * 100.0 / COALESCE(max_marks, total_questions) END), 0
                       ) AS avg_pct,
                       COALESCE(
                           MAX(CASE WHEN COALESCE(max_marks, total_questions) > 0
                               THEN score * 100.0 / COALESCE(max_marks, total_questions) END), 0
                       ) AS best_pct,
                       COALESCE(
                           SUM(score) * 100.0 /
                           NULLIF(SUM(COALESCE(max_marks, total_questions)), 0), 0
                       ) AS accuracy,
                       COALESCE(SUM(score), 0) AS earned_marks,
                       COALESCE(SUM(COALESCE(max_marks, total_questions)), 0) AS possible_marks
                FROM results
                WHERE user_id = ?
                """;

        String recentSql = """
                SELECT q.title, r.score, COALESCE(r.max_marks, r.total_questions) AS possible_marks, r.attempted_at
                FROM results r
                LEFT JOIN quizzes q ON q.id = r.quiz_id
                WHERE r.user_id = ?
                ORDER BY r.attempted_at DESC
                LIMIT 20
                """;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement summaryStatement =
                     connection.prepareStatement(summarySql);
             PreparedStatement recentStatement =
                     connection.prepareStatement(recentSql)) {

            summaryStatement.setInt(1, userId);

            String summary;

            try (ResultSet result = summaryStatement.executeQuery()) {
                result.next();

                summary = "PROGRESS SUMMARY\n"
                        + "Attempts: " + result.getInt("attempts")
                        + "\nAverage score: "
                        + df.format(result.getDouble("avg_pct")) + "%"
                        + "\nBest score: "
                        + df.format(result.getDouble("best_pct")) + "%"
                        + "\nWeighted score: "
                        + df.format(result.getDouble("accuracy")) + "%"
                        + "\nMarks earned: "
                        + df.format(result.getDouble("earned_marks"))
                        + " / " + df.format(result.getDouble("possible_marks"));
            }

            recentStatement.setInt(1, userId);

            DefaultTableModel model = new DefaultTableModel(
                    new Object[]{
                            "Quiz", "Score", "Percentage", "Attempt Date"
                    }, 0
            ) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

            try (ResultSet result = recentStatement.executeQuery()) {
                while (result.next()) {
                    double score = result.getDouble("score");
                    double total = result.getDouble("possible_marks");

                    String title = result.getString("title");
                    if (title == null) {
                        title = "Deleted Quiz";
                    }

                    model.addRow(new Object[]{
                            title,
                            score + " / " + total,
                            total > 0
                                    ? df.format(score * 100.0 / total) + "%"
                                    : "N/A",
                            result.getTimestamp("attempted_at")
                    });
                }
            }

            JTextArea summaryArea = new JTextArea(summary);
            summaryArea.setEditable(false);
            summaryArea.setFont(new Font("SansSerif", Font.BOLD, 13));
            summaryArea.setBackground(new Color(242, 246, 255));
            summaryArea.setBorder(new EmptyBorder(12, 12, 12, 12));

            JTable table = new JTable(model);
            table.setRowHeight(25);

            JPanel panel = new JPanel(new BorderLayout(0, 12));
            panel.add(summaryArea, BorderLayout.NORTH);
            panel.add(new JScrollPane(table), BorderLayout.CENTER);
            panel.setPreferredSize(new Dimension(760, 440));

            JOptionPane.showMessageDialog(
                    parent,
                    panel,
                    "My Progress Dashboard",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (SQLException ex) {
            dbError(parent, "Could not load progress", ex);
        }
    }

    // =========================================================
    // APPLICATION ENTRY POINT
    // =========================================================

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(
                        UIManager.getSystemLookAndFeelClassName()
                );
            } catch (Exception ignored) {
                // Use the system default look and feel.
            }

            Main app = new Main();
            app.setVisible(true);
        });
    }
}
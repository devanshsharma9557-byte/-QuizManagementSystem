package com.quiz.web;

import com.quiz.DBConnection;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Read-only catalogue. The desktop application owns all assessment actions. */
@WebServlet("/quizzes")
public final class QuizCatalogServlet extends HttpServlet {
    private static final String QUERY = """
            SELECT q.title, q.duration_minutes, COUNT(item.id) AS questions
            FROM quizzes q LEFT JOIN questions item ON q.id = item.quiz_id
            WHERE q.is_archived = FALSE
            GROUP BY q.id, q.title, q.duration_minutes
            ORDER BY q.title, q.id
            """;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        StringBuilder cards = new StringBuilder();
        try (Connection db = DBConnection.getConnection();
             PreparedStatement query = db.prepareStatement(QUERY);
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                int count = rows.getInt("questions");
                cards.append("<article><h2>").append(escape(rows.getString("title")))
                     .append("</h2><p>").append(rows.getInt("duration_minutes")).append(" min · ")
                     .append(count).append(count == 1 ? " question" : " questions")
                     .append("</p></article>");
            }
        } catch (SQLException ex) {
            log("Could not load the quiz catalogue", ex);
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Quiz catalogue temporarily unavailable");
            return;
        }
        response.setContentType("text/html;charset=UTF-8");
        response.getWriter().printf("""
                <!doctype html><html lang="en"><head><meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>Available quizzes | QuizMaster</title>
                <style>
                *{box-sizing:border-box}body{margin:0;background:#f0f4fc;color:#162543;font:1.05rem system-ui}
                main{max-width:65rem;margin:auto;padding:clamp(1rem,5vw,4rem)}
                header{color:#234faf;font-weight:750}h1{font-size:clamp(2rem,6vw,4rem);margin:.6em 0 .2em}
                section{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%%,18rem),1fr));gap:1rem;margin-top:2rem}
                article{background:white;border-top:4px solid #3764dc;padding:1.2rem;border-radius:.5rem;overflow-wrap:anywhere}
                h2{margin:0}p{line-height:1.5}
                </style></head><body><main><header>QuizMaster</header><h1>Available quizzes</h1>
                <p>Open the student portal in the desktop app to start an attempt.</p>
                <section aria-label="Quiz catalogue">%s</section></main></body></html>
                """, cards.isEmpty() ? "<p>No quizzes are currently available.</p>" : cards);
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}

package com.lostfound;

import com.lostfound.algorithm.MatchingAlgorithm;
import com.lostfound.dao.*;
import com.lostfound.gui.LoginFrame;
import com.lostfound.repository.*;
import com.lostfound.service.*;
import com.lostfound.threading.MatchingEngine;

import javax.swing.*;

/**
 * Application entry point for the Lost & Found Portal.
 *
 * Wiring order:
 *   DAOs → Repositories → MatchingEngine → Services → GUI
 *
 * The MatchingEngine is started as a daemon thread before the GUI is shown.
 * On JVM shutdown, the engine's daemon flag ensures it stops automatically.
 */
public class Application {

    public static void main(String[] args) {

        // ── 1. Instantiate DAOs ────────────────────────────────────
        UserDAO         userDAO         = new UserDAO();
        PostDAO         postDAO         = new PostDAO();
        MatchDAO        matchDAO        = new MatchDAO();
        NotificationDAO notificationDAO = new NotificationDAO();
        MessageDAO      messageDAO      = new MessageDAO();

        // ── 2. Instantiate Repositories ───────────────────────────
        UserRepository         userRepo   = new UserRepository(userDAO);
        PostRepository         postRepo   = new PostRepository(postDAO);
        MatchRepository        matchRepo  = new MatchRepository(matchDAO);
        NotificationRepository notifRepo  = new NotificationRepository(notificationDAO);
        MessageRepository      msgRepo    = new MessageRepository(messageDAO);

        // ── 3. Instantiate MatchingEngine (daemon thread) ─────────
        MatchingAlgorithm algorithm = new MatchingAlgorithm();
        MatchingEngine    engine    = new MatchingEngine(algorithm, postRepo, matchRepo);

        // ── 4. Instantiate Services ───────────────────────────────
        NotificationService notificationService =
                new NotificationService(notifRepo, msgRepo);
        AuthService  authService  = new AuthService(userRepo);
        MatchService matchService = new MatchService(matchRepo, postRepo, notificationService);
        PostService  postService  = new PostService(postRepo, engine);

        // ── 5. Start MatchingEngine daemon thread ─────────────────
        engine.start();
        System.out.println("[Application] MatchingEngine started.");

        // ── 6. Launch GUI on the Swing Event Dispatch Thread ──────
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                System.err.println("[Application] Could not set system look and feel: " + e.getMessage());
            }
            new LoginFrame(authService, postService, matchService, notificationService);
            System.out.println("[Application] GUI launched.");
        });

        // ── 7. Shutdown hook — engine is daemon so it dies with JVM ─
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            engine.stop();
            System.out.println("[Application] Shutdown complete.");
        }));
    }
}

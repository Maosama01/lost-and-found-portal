package com.lostfound.threading;

import com.lostfound.algorithm.MatchingAlgorithm;
import com.lostfound.interfaces.MatchingListener;
import com.lostfound.model.FoundPost;
import com.lostfound.model.LostPost;
import com.lostfound.model.Match;
import com.lostfound.model.Post;
import com.lostfound.model.enums.PostType;
import com.lostfound.repository.MatchRepository;
import com.lostfound.repository.PostRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Background daemon thread that continuously polls a queue of new posts
 * and runs the matching algorithm against opposite-type posts.
 *
 * Threading safety:
 * - Uses {@code volatile} for {@code running} and {@code pollIntervalMs} (visibility)
 * - Uses {@code ConcurrentLinkedQueue} for thread-safe offer/poll (lock-free)
 * - Runs as a daemon thread so it shuts down automatically with the JVM
 * - GUI callbacks must use SwingUtilities.invokeLater() inside listener implementations
 */
public class MatchingEngine implements Runnable {

    private final MatchingAlgorithm          algorithm;
    private final PostRepository             postRepository;
    private final MatchRepository            matchRepository;
    private final ConcurrentLinkedQueue<Post> matchQueue;
    private final List<MatchingListener>     listeners;

    /** Controls the engine loop. Marked volatile for cross-thread visibility. */
    private volatile boolean running;

    /** Milliseconds to sleep when the queue is empty. Marked volatile for tuning at runtime. */
    private volatile long pollIntervalMs;

    private Thread engineThread;

    /**
     * Constructs a MatchingEngine.
     * @param algorithm        the similarity algorithm to use
     * @param postRepository   source of candidate posts
     * @param matchRepository  destination for generated matches
     */
    public MatchingEngine(MatchingAlgorithm algorithm,
                          PostRepository postRepository,
                          MatchRepository matchRepository) {
        this.algorithm       = algorithm;
        this.postRepository  = postRepository;
        this.matchRepository = matchRepository;
        this.matchQueue      = new ConcurrentLinkedQueue<>();
        this.listeners       = new ArrayList<>();
        this.pollIntervalMs  = 2000L;
        this.running         = false;
    }

    /**
     * Starts the matching engine on a new daemon thread.
     * If already running, this call is a no-op.
     */
    public synchronized void start() {
        if (running) return;
        running = true;
        engineThread = new Thread(this, "MatchingEngine-Thread");
        engineThread.setDaemon(true);   // dies with the JVM — no hanging on shutdown
        engineThread.start();
        System.out.println("[MatchingEngine] Started.");
    }

    /**
     * Signals the engine to stop and waits for the thread to finish (up to 5s).
     */
    public synchronized void stop() {
        running = false;
        if (engineThread != null) {
            engineThread.interrupt();
            try { engineThread.join(5000); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        System.out.println("[MatchingEngine] Stopped.");
    }

    /**
     * Main engine loop. Runs until {@code running} is set to false.
     * - Polls the matchQueue for new posts
     * - Compares each new post against all opposite-type active posts
     * - Saves valid matches and notifies listeners
     * - Sleeps if the queue is empty
     */
    @Override
    public void run() {
        while (running && !Thread.currentThread().isInterrupted()) {
            Post newPost = matchQueue.poll();
            if (newPost != null) {
                processPost(newPost);
            } else {
                try { Thread.sleep(pollIntervalMs); }
                catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    /**
     * Processes a single post by comparing it to all opposite-type active posts.
     */
    private void processPost(Post newPost) {
        PostType oppositeType = newPost.getPostType() == PostType.LOST ? PostType.FOUND : PostType.LOST;
        List<Post> candidates = postRepository.findByType(oppositeType);
        int matchesGenerated = 0;

        for (Post candidate : candidates) {
            // Don't match a user's own post
            if (candidate.getUser() != null && newPost.getUser() != null
                    && candidate.getUser().getUserId() == newPost.getUser().getUserId()) continue;

            double score = algorithm.calculateSimilarity(newPost, candidate);
            if (algorithm.isValidMatch(score)) {
                String reason = algorithm.buildMatchReason(newPost, candidate);
                LostPost  lostPost;
                FoundPost foundPost;
                if (newPost.getPostType() == PostType.LOST) {
                    lostPost  = (LostPost) newPost;
                    foundPost = (FoundPost) candidate;
                } else {
                    lostPost  = (LostPost) candidate;
                    foundPost = (FoundPost) newPost;
                }
                Match match = new Match(0, lostPost, foundPost, score, reason);
                matchRepository.save(match);
                System.out.printf("[MatchingEngine] Match generated: %s ↔ %s (%.1f%%)%n",
                        lostPost.getTitle(), foundPost.getTitle(), score);
                final Match fm = match;
                listeners.forEach(l -> l.onMatchGenerated(fm));
                matchesGenerated++;
            }
        }
        final int count = matchesGenerated;
        listeners.forEach(l -> l.onMatchingComplete(count));
    }

    /**
     * Adds a post to the matching queue for asynchronous processing.
     * Thread-safe — can be called from the Swing EDT.
     * @param post the newly created post to enqueue
     */
    public void addToMatchQueue(Post post) {
        matchQueue.offer(post);
    }

    /** Returns the current number of posts waiting to be processed. */
    public int getQueueSize() {
        return matchQueue.size();
    }

    /** Registers a listener to receive match events. */
    public void addMatchingListener(MatchingListener listener) {
        listeners.add(listener);
    }

    /** Removes a previously registered listener. */
    public void removeMatchingListener(MatchingListener listener) {
        listeners.remove(listener);
    }

    /** Returns true if the engine thread is currently running. */
    public boolean isRunning() {
        return running;
    }

    /** Sets the polling interval (milliseconds to sleep when the queue is empty). */
    public void setPollIntervalMs(long ms) {
        this.pollIntervalMs = ms;
    }
}

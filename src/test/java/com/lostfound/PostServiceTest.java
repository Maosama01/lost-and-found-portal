package com.lostfound;

import com.lostfound.exceptions.DuplicatePostException;
import com.lostfound.exceptions.PostNotFoundException;
import com.lostfound.model.LostPost;
import com.lostfound.model.Post;
import com.lostfound.model.Student;
import com.lostfound.model.enums.PostStatus;
import com.lostfound.model.enums.PostType;
import com.lostfound.repository.PostRepository;
import com.lostfound.service.PostService;
import com.lostfound.threading.MatchingEngine;
import org.junit.Before;
import org.junit.Test;

import java.time.LocalDate;
import java.util.*;

import static org.junit.Assert.*;

/**
 * Unit tests for PostService.
 * Uses in-memory stubs — no DB or MatchingEngine thread required.
 */
public class PostServiceTest {

    private PostService postService;
    private List<Post>  inMemoryPosts;
    private Student     testUser;

    @Before
    public void setUp() {
        inMemoryPosts = new ArrayList<>();
        testUser      = new Student(1, "bob", "hash", "bob@test.com", "Bob", "EN002", "CS", 2);

        // Stub PostRepository
        PostRepository stubRepo = new PostRepository(null) {
            { items = inMemoryPosts; }

            @Override public void save(Post p)           { p.setPostId(inMemoryPosts.size() + 1); inMemoryPosts.add(p); }
            @Override public void update(Post p)         { inMemoryPosts.removeIf(x -> x.getPostId() == p.getPostId()); inMemoryPosts.add(p); }
            @Override public Optional<Post> findById(int id) { return inMemoryPosts.stream().filter(x -> x.getPostId() == id).findFirst(); }
            @Override public boolean delete(int id)      { return inMemoryPosts.removeIf(x -> x.getPostId() == id); }
            @Override public List<Post> findByUser(int uid) { return inMemoryPosts.stream().filter(p -> p.getUser() != null && p.getUser().getUserId() == uid).collect(java.util.stream.Collectors.toList()); }
            @Override public List<Post> findByType(PostType t) { return inMemoryPosts.stream().filter(p -> p.getPostType() == t).collect(java.util.stream.Collectors.toList()); }
        };

        // Stub MatchingEngine (no-op)
        MatchingEngine stubEngine = new MatchingEngine(null, null, null) {
            @Override public void addToMatchQueue(Post p) { /* no-op */ }
        };

        postService = new PostService(stubRepo, stubEngine);
    }

    @Test
    public void testCreatePostSuccess() throws DuplicatePostException {
        Post post = new LostPost(0, "My black wallet", "Lost my black leather wallet near cafeteria",
                testUser, "Wallet", "Cafeteria", LocalDate.now());
        postService.createPost(post);
        assertEquals("Post should be assigned an ID", 1, post.getPostId());
        assertEquals(1, postService.getPostsByUser(testUser.getUserId()).size());
    }

    @Test(expected = DuplicatePostException.class)
    public void testCreateDuplicatePostThrows() throws DuplicatePostException {
        Post post = new LostPost(0, "My black wallet", "Lost my black leather wallet",
                testUser, "Wallet", "Library", LocalDate.now());
        postService.createPost(post);
        // Same title in the same hour → DuplicatePostException
        Post dup = new LostPost(0, "My black wallet", "Wallet is gone",
                testUser, "Wallet", "Library", LocalDate.now());
        postService.createPost(dup);
    }

    @Test
    public void testGetPostById() throws DuplicatePostException, PostNotFoundException {
        Post post = new LostPost(0, "Blue Backpack", "Lost my blue nike backpack near gym",
                testUser, "Accessory", "Gym", LocalDate.now());
        postService.createPost(post);
        Post fetched = postService.getPostById(post.getPostId());
        assertEquals("Blue Backpack", fetched.getTitle());
    }

    @Test(expected = PostNotFoundException.class)
    public void testGetPostByIdNotFound() throws PostNotFoundException {
        postService.getPostById(999);
    }

    @Test
    public void testSearchPostsByKeyword() throws DuplicatePostException {
        Post p1 = new LostPost(0, "iPhone lost", "Lost my black iphone near the library",
                testUser, "Electronics", "Library", LocalDate.now());
        Post p2 = new LostPost(0, "Keys missing", "Lost my house keys near hostel block A",
                testUser, "Keys", "Hostel", LocalDate.now());
        postService.createPost(p1);
        postService.createPost(p2);

        List<Post> results = postService.searchPosts("iphone");
        assertEquals(1, results.size());
        assertEquals("iPhone lost", results.get(0).getTitle());
    }

    @Test
    public void testFilterByCategory() throws DuplicatePostException {
        Post p1 = new LostPost(0, "Laptop", "Lost my Dell laptop in lab",
                testUser, "Electronics", "Lab", LocalDate.now());
        Post p2 = new LostPost(0, "Jacket", "Lost my blue jacket near canteen",
                testUser, "Clothing", "Canteen", LocalDate.now());
        postService.createPost(p1);
        postService.createPost(p2);

        List<Post> electronics = postService.getPostsByCategory("Electronics");
        assertEquals(1, electronics.size());
        assertEquals("Electronics", electronics.get(0).getItemCategory());
    }

    @Test
    public void testStatistics() throws DuplicatePostException {
        postService.createPost(new LostPost(0, "Post One", "first post description",
                testUser, "Book", "Library", LocalDate.now()));
        postService.createPost(new LostPost(0, "Post Two", "second post description text",
                testUser, "Keys", "Canteen", LocalDate.now()));
        Map<String, Long> stats = postService.getPostStatistics();
        assertEquals(Long.valueOf(2), stats.get("total"));
        assertEquals(Long.valueOf(2), stats.get("active"));
        assertEquals(Long.valueOf(0), stats.get("matched"));
    }

    @Test
    public void testIncrementViews() throws DuplicatePostException {
        Post post = new LostPost(0, "Watch lost", "Lost my digital watch near sports ground",
                testUser, "Accessory", "Sports Ground", LocalDate.now());
        postService.createPost(post);
        int before = inMemoryPosts.get(0).getViewCount();
        postService.incrementViews(post.getPostId());
        int after = inMemoryPosts.stream()
                .filter(p -> p.getPostId() == post.getPostId())
                .findFirst().get().getViewCount();
        assertEquals(before + 1, after);
    }

    @Test
    public void testClosePost() throws DuplicatePostException, PostNotFoundException {
        Post post = new LostPost(0, "Bag lost", "Lost a red bag near main gate",
                testUser, "Accessory", "Main Gate", LocalDate.now());
        postService.createPost(post);
        postService.closePost(post.getPostId());
        Post updated = inMemoryPosts.stream()
                .filter(p -> p.getPostId() == post.getPostId()).findFirst().get();
        assertEquals(PostStatus.CLOSED, updated.getPostStatus());
    }
}

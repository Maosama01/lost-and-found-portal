package com.lostfound.repository;

import com.lostfound.dao.MatchDAO;
import com.lostfound.model.Match;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Repository for Match entities. Delegates persistence to MatchDAO. */
public class MatchRepository extends Repository<Match> {

    private final MatchDAO matchDAO;

    public MatchRepository(MatchDAO matchDAO) {
        this.matchDAO = matchDAO;
        loadAll();
    }

    private void loadAll() {
        try { items = matchDAO.findAll(); }
        catch (SQLException e) { System.err.println("MatchRepository load error: " + e.getMessage()); }
    }

    @Override public void save(Match match) {
        try { matchDAO.save(match); items.add(match); }
        catch (SQLException e) { throw new RuntimeException("Save match failed", e); }
    }

    @Override public void update(Match match) {
        try {
            matchDAO.update(match);
            items.removeIf(m -> m.getMatchId() == match.getMatchId());
            items.add(match);
        } catch (SQLException e) { throw new RuntimeException("Update match failed", e); }
    }

    @Override public Optional<Match> findById(int id) {
        return items.stream().filter(m -> m.getMatchId() == id).findFirst();
    }

    @Override public boolean delete(int id) {
        items.removeIf(m -> m.getMatchId() == id);
        return true;
    }

    /** Returns all matches involving the given post ID (as either side). */
    public List<Match> findByPost(int postId) {
        try { return matchDAO.findByPost(postId); }
        catch (SQLException e) { throw new RuntimeException("findByPost failed", e); }
    }
}

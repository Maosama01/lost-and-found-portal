package com.lostfound.repository;

import com.lostfound.dao.MessageDAO;
import com.lostfound.model.Message;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Repository for Message entities. Delegates persistence to MessageDAO. */
public class MessageRepository extends Repository<Message> {

    private final MessageDAO dao;

    public MessageRepository(MessageDAO dao) {
        this.dao = dao;
    }

    @Override public void save(Message m) {
        try { dao.save(m); items.add(m); }
        catch (SQLException e) { throw new RuntimeException("Save message failed", e); }
    }

    @Override public void update(Message m) {
        try {
            dao.update(m);
            items.removeIf(x -> x.getMessageId() == m.getMessageId());
            items.add(m);
        } catch (SQLException e) { throw new RuntimeException("Update message failed", e); }
    }

    @Override public Optional<Message> findById(int id) {
        return items.stream().filter(m -> m.getMessageId() == id).findFirst();
    }

    @Override public boolean delete(int id) {
        return items.removeIf(m -> m.getMessageId() == id);
    }

    public List<Message> findByMatch(int matchId) {
        try { return dao.findByMatch(matchId); }
        catch (SQLException e) { throw new RuntimeException("findByMatch messages failed", e); }
    }
}

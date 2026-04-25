package com.lostfound.repository;

import com.lostfound.dao.NotificationDAO;
import com.lostfound.model.Notification;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Repository for Notification entities. Delegates persistence to NotificationDAO. */
public class NotificationRepository extends Repository<Notification> {

    private final NotificationDAO dao;

    public NotificationRepository(NotificationDAO dao) {
        this.dao = dao;
    }

    @Override public void save(Notification n) {
        try { dao.save(n); items.add(n); }
        catch (SQLException e) { throw new RuntimeException("Save notification failed", e); }
    }

    @Override public void update(Notification n) {
        try {
            dao.update(n);
            items.removeIf(x -> x.getNotificationId() == n.getNotificationId());
            items.add(n);
        } catch (SQLException e) { throw new RuntimeException("Update notification failed", e); }
    }

    @Override public Optional<Notification> findById(int id) {
        return items.stream().filter(n -> n.getNotificationId() == id).findFirst();
    }

    @Override public boolean delete(int id) {
        return items.removeIf(n -> n.getNotificationId() == id);
    }

    public List<Notification> findByUser(int userId) {
        try { return dao.findByUser(userId); }
        catch (SQLException e) { throw new RuntimeException("findByUser notifications failed", e); }
    }
}

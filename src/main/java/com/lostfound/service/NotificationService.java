package com.lostfound.service;

import com.lostfound.interfaces.Notifiable;
import com.lostfound.model.Message;
import com.lostfound.model.Notification;
import com.lostfound.repository.MessageRepository;
import com.lostfound.repository.NotificationRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service layer for in-app notifications and user message exchange.
 */
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final MessageRepository      messageRepository;
    private final List<Notifiable>       listeners;

    public NotificationService(NotificationRepository notificationRepository,
                               MessageRepository messageRepository) {
        this.notificationRepository = notificationRepository;
        this.messageRepository      = messageRepository;
        this.listeners              = new ArrayList<>();
    }

    /**
     * Saves a notification and pushes an event to all Notifiable listeners.
     * @param notif the notification to create
     */
    public void createNotification(Notification notif) {
        notificationRepository.save(notif);
        final String title = notif.getTitle();
        listeners.forEach(l -> l.onPostActivity(title));
    }

    /**
     * Returns all unread notifications for a user, newest first.
     * @param userId the recipient's user ID
     * @return list of unread notifications
     */
    public List<Notification> getUnreadNotifications(int userId) {
        return notificationRepository.findByUser(userId).stream()
                .filter(n -> !n.isRead())
                .sorted(Comparator.comparing(Notification::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    /**
     * Returns the count of unread notifications for a user.
     * @param userId the user's ID
     * @return unread notification count
     */
    public int getUnreadCount(int userId) {
        return (int) notificationRepository.findByUser(userId).stream()
                .filter(n -> !n.isRead()).count();
    }

    /**
     * Marks a single notification as read.
     * @param notificationId the notification's ID
     */
    public void markAsRead(int notificationId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            n.markAsRead();
            notificationRepository.update(n);
        });
    }

    /**
     * Marks all notifications for a user as read.
     * @param userId the user's ID
     */
    public void markAllAsRead(int userId) {
        notificationRepository.findByUser(userId).stream()
                .filter(n -> !n.isRead())
                .forEach(n -> {
                    n.markAsRead();
                    notificationRepository.update(n);
                });
    }

    /**
     * Saves a new message and notifies all Notifiable listeners.
     * @param message the message to send
     */
    public void sendMessage(Message message) {
        messageRepository.save(message);
        final Message fm = message;
        listeners.forEach(l -> l.onMessageReceived(fm));
    }

    /**
     * Returns all messages in a match conversation, sorted oldest-first.
     * @param matchId the match ID
     * @return conversation message list
     */
    public List<Message> getConversation(int matchId) {
        return messageRepository.findByMatch(matchId).stream()
                .sorted(Comparator.comparing(Message::getCreatedAt))
                .collect(Collectors.toList());
    }

    /**
     * Marks all unread messages received by a specific user in a conversation as read.
     * @param matchId the match conversation ID
     * @param userId  the recipient user's ID
     */
    public void markConversationAsRead(int matchId, int userId) {
        messageRepository.findByMatch(matchId).stream()
                .filter(m -> m.getReceiver() != null
                          && m.getReceiver().getUserId() == userId
                          && !m.isRead())
                .forEach(m -> {
                    m.markAsRead();
                    messageRepository.update(m);
                });
    }

    /** Registers a Notifiable listener (e.g., a GUI component). */
    public void addNotifiableListener(Notifiable l) {
        listeners.add(l);
    }

    /** Removes a previously registered Notifiable listener. */
    public void removeNotifiableListener(Notifiable l) {
        listeners.remove(l);
    }
}

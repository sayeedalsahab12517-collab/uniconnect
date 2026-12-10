package com.uniconnect.repository;

import com.uniconnect.interfaces.Repository;
import com.uniconnect.model.Announcement;
import java.util.Set;

/**
 * Storage contract for announcements and per-user read marks.
 */
public interface AnnouncementRepository extends Repository<Announcement> {

    /**
     * Remembers that a user has read an announcement.
     *
     * @param announcementId the announcement
     * @param userId         the reader
     */
    void markRead(long announcementId, long userId);

    /**
     * Returns the ids of the announcements a user has read.
     *
     * @param userId the user
     * @return the read announcement ids
     */
    Set<Long> readIdsOf(long userId);
}

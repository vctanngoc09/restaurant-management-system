package vn.edu.ut.resto.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ut.resto.model.StaffNotification;
import vn.edu.ut.resto.model.enums.ERole;
import vn.edu.ut.resto.realtime.RealtimeEventType;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public interface StaffNotificationRepository extends JpaRepository<StaffNotification, Long> {
    @Query("""
            select distinct u.id from User u join u.roles r
            where u.status = vn.edu.ut.resto.model.enums.EUserStatus.ACTIVE and r.name in :roles
            """)
    List<Long> recipients(Set<ERole> roles);

    @Query("""
            select n from StaffNotification n where n.recipientId = :userId
            and n.type in :types and n.id < :before order by n.id desc
            """)
    List<StaffNotification> history(Long userId, Set<RealtimeEventType> types, long before, Pageable page);

    long countByRecipientIdAndTypeInAndReadAtIsNull(Long userId, Set<RealtimeEventType> types);

    @Modifying
    @Query("""
            update StaffNotification n set n.readAt = :now where n.recipientId = :userId
            and n.type in :types and n.readAt is null and n.id between :start and :end
            """)
    int markRead(Long userId, Set<RealtimeEventType> types, long start, long end, Instant now);

    @Modifying
    @Query("""
            update StaffNotification n set n.resolvedAt = :now, n.readAt = coalesce(n.readAt, :now)
            where n.requestId = :requestId and n.resolvedAt is null
            """)
    void resolve(Long requestId, Instant now);

    // Reading a service request does not mean a waiter has accepted it.
    @Transactional
    @Modifying
    @Query("""
            delete from StaffNotification n
            where (n.requestId is not null and n.resolvedAt <= :resolvedCutoff)
               or (n.requestId is null
                   and n.type <> vn.edu.ut.resto.realtime.RealtimeEventType.SERVICE_REQUEST_CREATED
                   and (n.readAt <= :readCutoff
                        or (n.readAt is null and n.occurredAt <= :unreadCutoff)))
            """)
    int deleteExpired(Instant readCutoff, Instant unreadCutoff, Instant resolvedCutoff);
}

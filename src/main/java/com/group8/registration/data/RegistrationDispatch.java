package com.group8.registration.data;

import java.time.Instant;
import java.util.List;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.group8.registration.soap.Ports.RegistrationCommand;
import static com.group8.registration.data.RegistrationRequestEntity.Status.QUEUED;

@Repository
class RegistrationDispatch {
    private final EntityManager database;

    RegistrationDispatch(EntityManager database) {
        this.database = database;
    }

    @Transactional(readOnly = true)
    public List<Long> dueRequests() {
        return database.createQuery("""
                select r.id from RegistrationRequestEntity r
                where r.status = :status and r.nextAttemptAt <= :now
                  and not exists (
                      select older.id from RegistrationRequestEntity older
                      where older.student = r.student and older.course = r.course
                        and older.status = :status and older.id < r.id)
                order by r.nextAttemptAt, r.id
                """, Long.class)
                .setParameter("status", QUEUED)
                .setParameter("now", Instant.now())
                .setMaxResults(20).getResultList();
    }

    @Transactional
    public RegistrationCommand claim(Long id) {
        var request = database.find(RegistrationRequestEntity.class, id, LockModeType.PESSIMISTIC_WRITE);
        Instant now = Instant.now();
        if (request == null || request.status != QUEUED || request.nextAttemptAt.isAfter(now)) {
            return null;
        }
        // A queued request becomes eligible again if publishing or processing was interrupted.
        request.nextAttemptAt = now.plusSeconds(30);
        var identifiers = database.getEntityManagerFactory().getPersistenceUnitUtil();
        return new RegistrationCommand(id.toString(),
                identifiers.getIdentifier(request.student).toString(),
                identifiers.getIdentifier(request.course).toString(), request.action.name());
    }
}

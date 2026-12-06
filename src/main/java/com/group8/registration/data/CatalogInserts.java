package com.group8.registration.data;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class CatalogInserts {
    private final EntityManager database;

    CatalogInserts(EntityManager database) {
        this.database = database;
    }

    @Transactional
    public void insert(Object entity) {
        database.persist(entity);
        database.flush();
    }
}

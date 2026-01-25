package com.retail.inventory.catalog_service.infrastructure.event.repository;

import com.retail.inventory.catalog_service.infrastructure.event.model.EventVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface EventVersionRepository extends JpaRepository<EventVersion, String> {
    @Modifying
    @Query(
            value = """
                INSERT INTO event_versions (aggregate_key, version)
                VALUES (:aggregate_key, :version)
                ON CONFLICT (aggregate_key)
                DO UPDATE SET version = GREATEST(event_versions.version, EXCLUDED.version)
            """,
            nativeQuery = true
    )
    void upsertVersion(@Param("aggregate_key") String aggregateKey, @Param("version") Long version);

    @Query(
            value = """
                INSERT INTO event_versions (aggregate_key, version)
                VALUES (:aggregate_key, 1)
                ON CONFLICT (aggregate_key)
                DO UPDATE SET version = event_versions.version + 1
                RETURNING version
            """,
            nativeQuery = true
    )
    Long incrementAndGetVersion(@Param("aggregate_key") String aggregateKey);

    @Query(
            value = """
                SELECT version
                FROM event_versions
                WHERE aggregate_key = :aggregate_key
            """,
            nativeQuery = true
    )
    Long findVersion(@Param("aggregate_key") String aggregateKey);
}

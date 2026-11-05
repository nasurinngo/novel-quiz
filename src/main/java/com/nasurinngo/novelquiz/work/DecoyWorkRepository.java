package com.nasurinngo.novelquiz.work;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DecoyWorkRepository extends JpaRepository<DecoyWork, Long> {

    @Query(value = "SELECT * FROM decoy_works ORDER BY random() LIMIT 1", nativeQuery = true)
    Optional<DecoyWork> findRandom();
}

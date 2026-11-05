package com.nasurinngo.novelquiz.work;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WorkRepository extends JpaRepository<Work, Long> {

    // 「ランダムに並べる」は DB ごとに書き方が違うので、PostgreSQL の SQL を直接書く（nativeQuery）

    @Query(value = "SELECT * FROM works ORDER BY random() LIMIT 1", nativeQuery = true)
    Optional<Work> findRandom();

    @Query(value = "SELECT * FROM works WHERE difficulty = :difficulty ORDER BY random() LIMIT 1", nativeQuery = true)
    Optional<Work> findRandomByDifficulty(short difficulty);

    // 不正解の選択肢用。正解の作品を除いて、重複なしで limit 件
    @Query(value = "SELECT * FROM works WHERE id <> :excludedId ORDER BY random() LIMIT :limit", nativeQuery = true)
    List<Work> findRandomExcluding(long excludedId, int limit);
}

package com.nasurinngo.novelquiz.work;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WorkRepository extends JpaRepository<Work, Long> {

    // メソッド名から SQL を自動生成（WHERE slug = ?）
    Optional<Work> findBySlug(String slug);

    // 「ランダムに並べる」は DB ごとに書き方が違うので、PostgreSQL の SQL を直接書く（nativeQuery）

    @Query(value = "SELECT * FROM works ORDER BY random() LIMIT 1", nativeQuery = true)
    Optional<Work> findRandom();

    @Query(value = "SELECT * FROM works WHERE difficulty = :difficulty ORDER BY random() LIMIT 1", nativeQuery = true)
    Optional<Work> findRandomByDifficulty(short difficulty);

    // 出題済みを除いて選ぶ用。NOT IN () は SQL として不正なので、excludedIds は空にしないこと

    @Query(value = "SELECT * FROM works WHERE id NOT IN (:excludedIds) ORDER BY random() LIMIT 1", nativeQuery = true)
    Optional<Work> findRandomNotIn(Collection<Long> excludedIds);

    @Query(value = "SELECT * FROM works WHERE difficulty = :difficulty AND id NOT IN (:excludedIds) ORDER BY random() LIMIT 1", nativeQuery = true)
    Optional<Work> findRandomByDifficultyNotIn(short difficulty, Collection<Long> excludedIds);

    // 不正解の選択肢用。正解の作品を除いて、重複なしで limit 件
    @Query(value = "SELECT * FROM works WHERE id <> :excludedId ORDER BY random() LIMIT :limit", nativeQuery = true)
    List<Work> findRandomExcluding(long excludedId, int limit);
}

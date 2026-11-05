package com.nasurinngo.novelquiz.work;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

// ローカルの PostgreSQL（Flyway 投入済みのデータ）に対して実行する
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class WorkRepositoryTest {

    @Autowired
    WorkRepository repository;

    @Test
    void findRandom_returnsWorkWithAuthor() {
        Work work = repository.findRandom().orElseThrow();

        assertThat(work.getTitle()).isNotBlank();
        assertThat(work.getOpeningText()).isNotBlank();
        assertThat(work.getAuthor().getName()).isNotBlank();
    }

    @Test
    void findRandomByDifficulty_returnsOnlyThatDifficulty() {
        for (short difficulty = 1; difficulty <= 3; difficulty++) {
            Work work = repository.findRandomByDifficulty(difficulty).orElseThrow();

            assertThat(work.getDifficulty()).isEqualTo(difficulty);
        }
    }

    @Test
    void findRandomExcluding_returnsDistinctWorksWithoutExcludedOne() {
        Work answer = repository.findRandom().orElseThrow();

        List<Work> others = repository.findRandomExcluding(answer.getId(), 3);

        assertThat(others).hasSize(3);
        assertThat(others).extracting(Work::getId)
                .doesNotContain(answer.getId())
                .doesNotHaveDuplicates();
    }
}

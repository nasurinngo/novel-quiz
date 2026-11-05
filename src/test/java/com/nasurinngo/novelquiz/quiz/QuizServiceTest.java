package com.nasurinngo.novelquiz.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.nasurinngo.novelquiz.work.Work;
import com.nasurinngo.novelquiz.work.WorkRepository;

@SpringBootTest
class QuizServiceTest {

    @Autowired
    QuizService quizService;

    @Autowired
    QuizTokenCodec tokenCodec;

    @Autowired
    WorkRepository workRepository;

    @Test
    void createQuestion_hasFourDistinctChoicesIncludingAnswer() {
        QuizQuestion question = quizService.createQuestion(null, List.of());
        long answerId = tokenCodec.decode(question.token());

        assertThat(question.choices()).hasSize(QuizService.CHOICE_COUNT);
        assertThat(question.choices()).extracting(QuizChoice::workId)
                .doesNotHaveDuplicates()
                .contains(answerId);
        Work answer = workRepository.findById(answerId).orElseThrow();
        assertThat(question.openingText()).isEqualTo(QuizService.mask(answer, answer.getOpeningText()));
        assertThat(question.hints()).hasSize(2);
    }

    @Test
    void createQuestion_withDifficulty_picksAnswerOfThatDifficulty() {
        QuizQuestion question = quizService.createQuestion((short) 3, List.of());
        long answerId = tokenCodec.decode(question.token());

        assertThat(workRepository.findById(answerId).orElseThrow().getDifficulty()).isEqualTo((short) 3);
    }

    @Test
    void createQuestion_avoidsExcludedWorks() {
        List<Long> level3Ids = workRepository.findAll().stream()
                .filter(w -> w.getDifficulty() == 3)
                .map(Work::getId)
                .toList();
        Long remaining = level3Ids.get(0);
        List<Long> excluded = level3Ids.subList(1, level3Ids.size());

        QuizQuestion question = quizService.createQuestion((short) 3, excluded);

        assertThat(tokenCodec.decode(question.token())).isEqualTo(remaining);
    }

    @Test
    void createQuestion_whenAllExcluded_startsOver() {
        List<Long> allIds = workRepository.findAll().stream().map(Work::getId).toList();

        QuizQuestion question = quizService.createQuestion(null, allIds);

        assertThat(allIds).contains(tokenCodec.decode(question.token()));
    }

    @Test
    void createQuestion_sometimesIncludesDecoy_andDecoyIsWrong() {
        // 確率 1/2 なので、40問あればダミーが1度も出ない確率は 1兆分の1 程度
        QuizQuestion withDecoy = null;
        for (int i = 0; i < 40 && withDecoy == null; i++) {
            QuizQuestion q = quizService.createQuestion(null, List.of());
            assertThat(q.choices()).hasSize(QuizService.CHOICE_COUNT)
                    .extracting(QuizChoice::workId).doesNotHaveDuplicates();
            if (q.choices().stream().anyMatch(c -> c.workId() < 0)) {
                withDecoy = q;
            }
        }
        assertThat(withDecoy).isNotNull();
        assertThat(withDecoy.choices()).filteredOn(c -> c.workId() < 0).hasSize(1);

        long decoyId = withDecoy.choices().stream()
                .filter(c -> c.workId() < 0).findFirst().orElseThrow().workId();
        assertThat(quizService.answer(withDecoy.token(), decoyId).correct()).isFalse();
    }

    @Test
    void mask_hidesTitleAndExtraWords() {
        Work rashomon = workRepository.findBySlug("rashomon").orElseThrow();
        assertThat(QuizService.mask(rashomon, rashomon.getOpeningText()))
                .doesNotContain("羅生門").contains("、○○の下で");

        Work melos = workRepository.findBySlug("hashire-merosu").orElseThrow();
        assertThat(QuizService.mask(melos, melos.getOpeningText()))
                .doesNotContain("メロス").startsWith("○○は激怒した。");
    }

    @Test
    void everyWork_hasTwoHintsWithoutAnswerWords() {
        // ヒントに答え（作品名・伏字指定の語）が残っていないことを全作品で確かめる
        for (Work work : workRepository.findAll()) {
            assertThat(work.getHints()).as(work.getSlug()).hasSize(2);
            for (String hint : work.getHints()) {
                String masked = QuizService.mask(work, hint);
                assertThat(masked).as(work.getSlug()).doesNotContain(work.getTitle());
                for (String word : work.getMaskedWords()) {
                    assertThat(masked).as(work.getSlug()).doesNotContain(word);
                }
            }
        }
    }

    @Test
    void answer_returnsUnmaskedOpeningAndSource() {
        Work rashomon = workRepository.findBySlug("rashomon").orElseThrow();

        AnswerResult result = quizService.answer(tokenCodec.encode(rashomon.getId()), rashomon.getId());

        assertThat(result.openingText()).contains("羅生門の下で");
        assertThat(result.sourceUrl()).startsWith("https://www.aozora.gr.jp/");
    }

    @Test
    void answer_correctChoice() {
        QuizQuestion question = quizService.createQuestion(null, List.of());
        long answerId = tokenCodec.decode(question.token());

        AnswerResult result = quizService.answer(question.token(), answerId);

        assertThat(result.correct()).isTrue();
        assertThat(result.answer().workId()).isEqualTo(answerId);
        assertThat(result.slug()).isNotBlank();
    }

    @Test
    void answer_wrongChoice_stillTellsTheAnswer() {
        QuizQuestion question = quizService.createQuestion(null, List.of());
        long answerId = tokenCodec.decode(question.token());
        long wrongId = question.choices().stream()
                .mapToLong(QuizChoice::workId)
                .filter(id -> id != answerId)
                .findFirst().orElseThrow();

        AnswerResult result = quizService.answer(question.token(), wrongId);

        assertThat(result.correct()).isFalse();
        assertThat(result.answer().workId()).isEqualTo(answerId);
    }

    @Test
    void answer_invalidToken_isRejected() {
        assertThatThrownBy(() -> quizService.answer("broken", 1))
                .isInstanceOf(InvalidQuizTokenException.class);
    }
}

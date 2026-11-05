package com.nasurinngo.novelquiz.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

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
        QuizQuestion question = quizService.createQuestion(null);
        long answerId = tokenCodec.decode(question.token());

        assertThat(question.choices()).hasSize(QuizService.CHOICE_COUNT);
        assertThat(question.choices()).extracting(QuizChoice::workId)
                .doesNotHaveDuplicates()
                .contains(answerId);
        assertThat(question.openingText())
                .isEqualTo(workRepository.findById(answerId).orElseThrow().getOpeningText());
    }

    @Test
    void createQuestion_withDifficulty_picksAnswerOfThatDifficulty() {
        QuizQuestion question = quizService.createQuestion((short) 3);
        long answerId = tokenCodec.decode(question.token());

        assertThat(workRepository.findById(answerId).orElseThrow().getDifficulty()).isEqualTo((short) 3);
    }

    @Test
    void answer_correctChoice() {
        QuizQuestion question = quizService.createQuestion(null);
        long answerId = tokenCodec.decode(question.token());

        AnswerResult result = quizService.answer(question.token(), answerId);

        assertThat(result.correct()).isTrue();
        assertThat(result.answer().workId()).isEqualTo(answerId);
        assertThat(result.slug()).isNotBlank();
    }

    @Test
    void answer_wrongChoice_stillTellsTheAnswer() {
        QuizQuestion question = quizService.createQuestion(null);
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

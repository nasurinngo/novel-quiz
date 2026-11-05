package com.nasurinngo.novelquiz.quiz;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nasurinngo.novelquiz.work.Work;
import com.nasurinngo.novelquiz.work.WorkRepository;

// readOnly のトランザクション内で処理するので、LAZY の著者もこの中なら読み込める
@Service
@Transactional(readOnly = true)
public class QuizService {

    static final int CHOICE_COUNT = 4;

    private final WorkRepository workRepository;
    private final QuizTokenCodec tokenCodec;

    public QuizService(WorkRepository workRepository, QuizTokenCodec tokenCodec) {
        this.workRepository = workRepository;
        this.tokenCodec = tokenCodec;
    }

    /** difficulty が null なら全難易度から出題する */
    public QuizQuestion createQuestion(Short difficulty) {
        Optional<Work> picked = (difficulty == null)
                ? workRepository.findRandom()
                : workRepository.findRandomByDifficulty(difficulty);
        Work answer = picked.orElseThrow(() -> new IllegalStateException("出題できる作品がありません"));

        List<Work> works = new ArrayList<>(workRepository.findRandomExcluding(answer.getId(), CHOICE_COUNT - 1));
        works.add(answer);
        Collections.shuffle(works);

        return new QuizQuestion(
                tokenCodec.encode(answer.getId()),
                answer.getOpeningText(),
                works.stream().map(QuizChoice::from).toList());
    }

    public AnswerResult answer(String token, long choiceWorkId) {
        long answerId = tokenCodec.decode(token);
        Work answer = workRepository.findById(answerId).orElseThrow(InvalidQuizTokenException::new);

        return new AnswerResult(choiceWorkId == answerId, QuizChoice.from(answer), answer.getSlug());
    }
}

package com.nasurinngo.novelquiz.quiz;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nasurinngo.novelquiz.work.DecoyWork;
import com.nasurinngo.novelquiz.work.DecoyWorkRepository;
import com.nasurinngo.novelquiz.work.Work;
import com.nasurinngo.novelquiz.work.WorkRepository;

// readOnly のトランザクション内で処理するので、LAZY の著者もこの中なら読み込める
@Service
@Transactional(readOnly = true)
public class QuizService {

    static final int CHOICE_COUNT = 4;

    // 不正解の選択肢の1つをダミー作品にする確率
    static final double DECOY_RATE = 0.5;

    private final WorkRepository workRepository;
    private final DecoyWorkRepository decoyWorkRepository;
    private final QuizTokenCodec tokenCodec;

    public QuizService(WorkRepository workRepository, DecoyWorkRepository decoyWorkRepository,
            QuizTokenCodec tokenCodec) {
        this.workRepository = workRepository;
        this.decoyWorkRepository = decoyWorkRepository;
        this.tokenCodec = tokenCodec;
    }

    /**
     * difficulty が null なら全難易度から出題する。
     * excludedIds（出題済み）は避けるが、全部出し切っていたら避けずに選ぶ（一巡）。
     */
    public QuizQuestion createQuestion(Short difficulty, Collection<Long> excludedIds) {
        Work answer = pickAnswer(difficulty, excludedIds)
                .or(() -> pickAnswer(difficulty, List.of()))
                .orElseThrow(() -> new IllegalStateException("出題できる作品がありません"));

        Optional<DecoyWork> decoy = (ThreadLocalRandom.current().nextDouble() < DECOY_RATE)
                ? decoyWorkRepository.findRandom()
                : Optional.empty();
        int otherWorkCount = CHOICE_COUNT - 1 - (decoy.isPresent() ? 1 : 0);

        List<QuizChoice> choices = new ArrayList<>();
        choices.add(QuizChoice.from(answer));
        workRepository.findRandomExcluding(answer.getId(), otherWorkCount)
                .forEach(w -> choices.add(QuizChoice.from(w)));
        decoy.ifPresent(d -> choices.add(QuizChoice.from(d)));
        Collections.shuffle(choices);

        return new QuizQuestion(
                tokenCodec.encode(answer.getId()),
                mask(answer, answer.getOpeningText()),
                answer.getHints().stream().map(hint -> mask(answer, hint)).toList(),
                choices);
    }

    public AnswerResult answer(String token, long choiceWorkId) {
        long answerId = tokenCodec.decode(token);
        Work answer = workRepository.findById(answerId).orElseThrow(InvalidQuizTokenException::new);

        return new AnswerResult(
                choiceWorkId == answerId,
                QuizChoice.from(answer),
                answer.getSlug(),
                answer.getOpeningText(),
                answer.getSourceUrl());
    }

    private Optional<Work> pickAnswer(Short difficulty, Collection<Long> excludedIds) {
        if (excludedIds.isEmpty()) {
            return (difficulty == null)
                    ? workRepository.findRandom()
                    : workRepository.findRandomByDifficulty(difficulty);
        }
        return (difficulty == null)
                ? workRepository.findRandomNotIn(excludedIds)
                : workRepository.findRandomByDifficultyNotIn(difficulty, excludedIds);
    }

    // 伏字は語の長さによらず固定（文字数から答えを推測されないように）
    static final String MASK = "○○";

    /** 文章（書き出しやヒント）の中の作品名と、作品ごとに指定した語を伏字にする */
    static String mask(Work work, String text) {
        List<String> words = new ArrayList<>(work.getMaskedWords());
        words.add(work.getTitle());
        // 長い語から置換する（短い語が長い語の一部を先に壊さないように）
        words.sort(Comparator.comparingInt(String::length).reversed());

        for (String word : words) {
            text = text.replace(word, MASK);
        }
        return text;
    }
}

package com.nasurinngo.novelquiz.quiz;

import com.nasurinngo.novelquiz.work.DecoyWork;
import com.nasurinngo.novelquiz.work.Work;

// workId がマイナスの選択肢はダミー作品（必ず不正解）
public record QuizChoice(long workId, String title, String authorName) {

    static QuizChoice from(Work work) {
        return new QuizChoice(work.getId(), work.getTitle(), work.getAuthor().getName());
    }

    static QuizChoice from(DecoyWork decoy) {
        return new QuizChoice(-decoy.getId(), decoy.getTitle(), decoy.getAuthorName());
    }
}

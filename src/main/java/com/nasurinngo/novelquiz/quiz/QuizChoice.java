package com.nasurinngo.novelquiz.quiz;

import com.nasurinngo.novelquiz.work.Work;

public record QuizChoice(long workId, String title, String authorName) {

    static QuizChoice from(Work work) {
        return new QuizChoice(work.getId(), work.getTitle(), work.getAuthor().getName());
    }
}

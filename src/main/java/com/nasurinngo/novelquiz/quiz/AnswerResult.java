package com.nasurinngo.novelquiz.quiz;

// slug は解説ページ（/works/{slug}）へのリンク用
public record AnswerResult(boolean correct, QuizChoice answer, String slug) {
}

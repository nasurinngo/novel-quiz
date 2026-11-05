package com.nasurinngo.novelquiz.quiz;

// slug は解説ページ（/works/{slug}）へのリンク用。openingText は伏字なしの原文
public record AnswerResult(boolean correct, QuizChoice answer, String slug, String openingText, String sourceUrl) {
}

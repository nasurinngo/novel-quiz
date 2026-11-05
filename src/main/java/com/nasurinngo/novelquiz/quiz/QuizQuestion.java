package com.nasurinngo.novelquiz.quiz;

import java.util.List;

// 正解は含めない。token の中に暗号化して入っている
public record QuizQuestion(String token, String openingText, List<QuizChoice> choices) {
}

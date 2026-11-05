package com.nasurinngo.novelquiz.quiz;

import java.util.List;

// 正解は含めない。token の中に暗号化して入っている。hints は書き出しの続き（伏字済み）
public record QuizQuestion(String token, String openingText, List<String> hints, List<QuizChoice> choices) {
}

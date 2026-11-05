package com.nasurinngo.novelquiz.quiz;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AnswerRequest(@NotBlank String token, @NotNull Long workId) {
}

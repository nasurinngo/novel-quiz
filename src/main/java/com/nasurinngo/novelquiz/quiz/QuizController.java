package com.nasurinngo.novelquiz.quiz;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/quiz")
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    // exclude は出題済みの作品 id（カンマ区切り）。URL が長くなりすぎないよう上限を設ける
    @GetMapping
    public QuizQuestion question(
            @RequestParam(required = false) @Min(1) @Max(3) Short difficulty,
            @RequestParam(required = false) @Size(max = 100) List<Long> exclude) {
        return quizService.createQuestion(difficulty, exclude == null ? List.of() : exclude);
    }

    @PostMapping("/answer")
    public AnswerResult answer(@RequestBody @Valid AnswerRequest request) {
        return quizService.answer(request.token(), request.workId());
    }

    // トークンが壊れている・再起動前のもの → 400 と理由を JSON で返す
    @ExceptionHandler(InvalidQuizTokenException.class)
    ProblemDetail handleInvalidToken(InvalidQuizTokenException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }
}

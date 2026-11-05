package com.nasurinngo.novelquiz.quiz;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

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

    @GetMapping
    public QuizQuestion question(@RequestParam(required = false) @Min(1) @Max(3) Short difficulty) {
        return quizService.createQuestion(difficulty);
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

package com.nasurinngo.novelquiz.quiz;

public class InvalidQuizTokenException extends RuntimeException {

    public InvalidQuizTokenException() {
        super("クイズのトークンが不正か、有効期限が切れています");
    }
}

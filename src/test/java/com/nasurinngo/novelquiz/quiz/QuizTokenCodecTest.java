package com.nasurinngo.novelquiz.quiz;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

// Spring を起動しない、ただの JUnit テスト（速い）
class QuizTokenCodecTest {

    QuizTokenCodec codec = new QuizTokenCodec();

    @Test
    void decode_returnsEncodedId() {
        assertThat(codec.decode(codec.encode(17))).isEqualTo(17);
    }

    @Test
    void encode_sameIdGivesDifferentTokens() {
        // 毎回同じトークンだと「このトークンなら答えはこれ」と覚えられてしまう
        assertThat(codec.encode(17)).isNotEqualTo(codec.encode(17));
    }

    @Test
    void decode_rejectsTamperedToken() {
        String token = codec.encode(17);
        char replaced = token.charAt(20) == 'A' ? 'B' : 'A';
        String tampered = token.substring(0, 20) + replaced + token.substring(21);

        assertThatThrownBy(() -> codec.decode(tampered)).isInstanceOf(InvalidQuizTokenException.class);
    }

    @Test
    void decode_rejectsTokenFromAnotherKey() {
        // サーバー再起動前に発行されたトークンを想定
        String token = new QuizTokenCodec().encode(17);

        assertThatThrownBy(() -> codec.decode(token)).isInstanceOf(InvalidQuizTokenException.class);
    }

    @Test
    void decode_rejectsGarbage() {
        assertThatThrownBy(() -> codec.decode(null)).isInstanceOf(InvalidQuizTokenException.class);
        assertThatThrownBy(() -> codec.decode("")).isInstanceOf(InvalidQuizTokenException.class);
        assertThatThrownBy(() -> codec.decode("not a token!")).isInstanceOf(InvalidQuizTokenException.class);
    }
}

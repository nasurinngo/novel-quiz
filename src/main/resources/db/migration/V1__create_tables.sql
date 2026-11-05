-- 著者
CREATE TABLE authors (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    name_kana   VARCHAR(100),
    bio         TEXT,                       -- 作家紹介（解説ページ用）
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- 作品
CREATE TABLE works (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    slug            VARCHAR(100) NOT NULL UNIQUE,   -- 解説ページの URL（/works/{slug}）
    title           VARCHAR(200) NOT NULL,
    author_id       BIGINT       NOT NULL REFERENCES authors (id),
    opening_text    TEXT         NOT NULL,          -- クイズで表示する書き出し
    published_year  SMALLINT,
    difficulty      SMALLINT     NOT NULL DEFAULT 2
                    CHECK (difficulty BETWEEN 1 AND 3),  -- 1:初級 2:中級 3:上級
    source_url      VARCHAR(500) NOT NULL,          -- 青空文庫の図書カード URL（出典）
    synopsis        TEXT,                           -- あらすじ（解説ページ用）
    highlights      TEXT,                           -- 読みどころ（解説ページ用）
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- PostgreSQL は外部キーに自動でインデックスを作らないため明示的に作る
CREATE INDEX idx_works_author_id ON works (author_id);

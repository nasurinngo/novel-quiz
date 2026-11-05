package com.nasurinngo.novelquiz.work;

import java.util.List;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "works")
public class Work {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String slug;

    private String title;

    // 著者は必要になったときに読み込む（LAZY）。書き出しだけ使う場面で余計な SQL を出さないため
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private Author author;

    private String openingText;

    private Short publishedYear;

    private short difficulty;

    private String sourceUrl;

    private String synopsis;

    private String highlights;

    // PostgreSQL の配列型（TEXT[]）
    @JdbcTypeCode(SqlTypes.ARRAY)
    private List<String> maskedWords;

    // 書き出しの続き（ヒント用）
    @JdbcTypeCode(SqlTypes.ARRAY)
    private List<String> hints;

    protected Work() {
    }

    public Long getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getTitle() {
        return title;
    }

    public Author getAuthor() {
        return author;
    }

    public String getOpeningText() {
        return openingText;
    }

    public Short getPublishedYear() {
        return publishedYear;
    }

    public short getDifficulty() {
        return difficulty;
    }

    public String getSourceUrl() {
        return sourceUrl;
    }

    public String getSynopsis() {
        return synopsis;
    }

    public String getHighlights() {
        return highlights;
    }

    public List<String> getMaskedWords() {
        return maskedWords;
    }

    public List<String> getHints() {
        return hints;
    }
}

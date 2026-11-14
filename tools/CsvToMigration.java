import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 作品の CSV から、Flyway のマイグレーション SQL を作るツール。
 *
 * 使い方（プロジェクトのルートで）:
 *   java tools/CsvToMigration.java works.csv src/main/resources/db/migration/V7__add_works.sql
 *
 * アプリの jar には含めない。java コマンドにソースファイルを直接渡して実行する（ビルド不要）。
 * CSV の形式は tools/README.md を参照。
 */
public class CsvToMigration {

    static final List<String> REQUIRED = List.of("slug", "title", "author", "difficulty", "source_url", "opening_text");
    static final List<String> OPTIONAL = List.of("author_kana", "published_year", "hint1", "hint2", "masked_words");
    static final Pattern SLUG = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");
    static final Pattern MIGRATION_NAME = Pattern.compile("V\\d+__[A-Za-z0-9_]+\\.sql");

    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            System.err.println("使い方: java tools/CsvToMigration.java <入力.csv> <出力.sql>");
            System.exit(2);
        }
        Path in = Path.of(args[0]);
        Path out = Path.of(args[1]);

        List<String> errors = new ArrayList<>();
        if (!MIGRATION_NAME.matcher(out.getFileName().toString()).matches()) {
            errors.add("出力ファイル名は V7__add_works.sql のような形にしてください（V＋番号＋__＋英数字の説明）");
        }
        // 適用済みのマイグレーションを書き換えると、Flyway が起動時にエラーにする。上書きはしない
        if (Files.exists(out)) {
            errors.add("出力ファイルがすでにあります。別の番号にしてください: " + out);
        }

        List<Map<String, String>> rows = errors.isEmpty() ? readRows(in, errors) : List.of();
        if (errors.isEmpty()) {
            validate(rows, errors);
        }
        if (!errors.isEmpty()) {
            System.err.println("エラーがあるので SQL は作りませんでした:");
            errors.forEach(e -> System.err.println("  - " + e));
            System.exit(1);
        }

        Files.writeString(out, toSql(rows, in.getFileName().toString()), StandardCharsets.UTF_8);
        System.out.println(rows.size() + " 作品の SQL を作りました: " + out);
    }

    // ---- CSV を読む ----

    static List<Map<String, String>> readRows(Path in, List<String> errors) throws IOException {
        String text;
        try {
            // 不正なバイトを黙って置き換えず、エラーにする（Shift_JIS の CSV を文字化けしたまま取り込まないため）
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(Files.readAllBytes(in)))
                    .toString();
        } catch (CharacterCodingException e) {
            errors.add("CSV が UTF-8 ではありません。Excel なら「CSV UTF-8（コンマ区切り）」で保存してください");
            return List.of();
        }
        if (text.startsWith("﻿")) {
            text = text.substring(1); // Excel が付ける BOM
        }

        List<List<String>> records = parseCsv(text, errors);
        if (records.isEmpty()) {
            errors.add("CSV が空です");
            return List.of();
        }

        List<String> header = records.get(0).stream().map(String::trim).toList();
        for (String name : REQUIRED) {
            if (!header.contains(name)) {
                errors.add("見出しに「" + name + "」の列がありません");
            }
        }
        for (String name : header) {
            if (!REQUIRED.contains(name) && !OPTIONAL.contains(name)) {
                errors.add("知らない列があります: " + name);
            }
        }
        if (!errors.isEmpty()) {
            return List.of();
        }

        List<Map<String, String>> rows = new ArrayList<>();
        for (int i = 1; i < records.size(); i++) {
            List<String> record = records.get(i);
            if (record.stream().allMatch(String::isBlank)) {
                continue; // 空行
            }
            if (record.size() != header.size()) {
                errors.add((i + 1) + "件目: 列の数が見出しと違います（" + record.size() + " 列）");
                continue;
            }
            Map<String, String> row = new HashMap<>();
            row.put("#", String.valueOf(i + 1));
            for (int c = 0; c < header.size(); c++) {
                row.put(header.get(c), record.get(c).replace("\r\n", "\n").strip());
            }
            rows.add(row);
        }
        if (rows.isEmpty() && errors.isEmpty()) {
            errors.add("作品の行がありません");
        }
        return rows;
    }

    /** RFC 4180 形式の CSV を読む。"…" で囲んだ欄は、カンマ・改行・""（" そのもの）を含められる */
    static List<List<String>> parseCsv(String text, List<String> errors) {
        List<List<String>> records = new ArrayList<>();
        List<String> record = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (quoted) {
                if (ch == '"' && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else if (ch == '"') {
                    quoted = false;
                } else {
                    field.append(ch);
                }
            } else if (ch == '"' && field.isEmpty()) {
                quoted = true;
            } else if (ch == ',') {
                record.add(field.toString());
                field.setLength(0);
            } else if (ch == '\n') {
                record.add(field.toString());
                field.setLength(0);
                records.add(record);
                record = new ArrayList<>();
            } else if (ch != '\r') {
                field.append(ch);
            }
        }
        if (quoted) {
            errors.add("\" が閉じられていません");
        }
        if (!field.isEmpty() || !record.isEmpty()) {
            record.add(field.toString());
            records.add(record);
        }
        return records;
    }

    // ---- 内容のチェック（DB の制約と同じ条件を、SQL を作る前に確かめる） ----

    static void validate(List<Map<String, String>> rows, List<String> errors) {
        Map<String, String> seenSlugs = new HashMap<>();
        for (Map<String, String> row : rows) {
            String at = row.get("#") + "件目";
            String slug = get(row, "slug");
            if (!slug.isEmpty()) {
                at += "（" + slug + "）";
            }

            for (String name : REQUIRED) {
                if (get(row, name).isEmpty()) {
                    errors.add(at + ": " + name + " が空です");
                }
            }
            if (!slug.isEmpty() && !SLUG.matcher(slug).matches()) {
                errors.add(at + ": slug は英小文字・数字・ハイフンだけにしてください");
            }
            if (!slug.isEmpty() && seenSlugs.putIfAbsent(slug, at) != null) {
                errors.add(at + ": slug が " + seenSlugs.get(slug) + " と重複しています");
            }
            checkLength(errors, at, "slug", slug, 100);
            checkLength(errors, at, "title", get(row, "title"), 200);
            checkLength(errors, at, "author", get(row, "author"), 100);
            checkLength(errors, at, "author_kana", get(row, "author_kana"), 100);
            checkLength(errors, at, "source_url", get(row, "source_url"), 500);

            String difficulty = get(row, "difficulty");
            if (!difficulty.isEmpty() && !difficulty.matches("[123]")) {
                errors.add(at + ": difficulty は 1 から 3 にしてください");
            }
            String year = get(row, "published_year");
            if (!year.isEmpty() && !year.matches("\\d{3,4}")) {
                errors.add(at + ": published_year は西暦の数字にしてください");
            }
            String url = get(row, "source_url");
            if (!url.isEmpty() && !url.matches("https?://.+")) {
                errors.add(at + ": source_url は http:// か https:// で始めてください");
            }
            if (get(row, "hint1").isEmpty() && !get(row, "hint2").isEmpty()) {
                errors.add(at + ": hint2 だけがあります。1つだけなら hint1 に入れてください");
            }
        }
    }

    static void checkLength(List<String> errors, String at, String name, String value, int max) {
        if (value.length() > max) {
            errors.add(at + ": " + name + " が長すぎます（" + max + " 文字まで）");
        }
    }

    static String get(Map<String, String> row, String name) {
        return row.getOrDefault(name, "");
    }

    // ---- SQL を作る ----

    static String toSql(List<Map<String, String>> rows, String sourceName) {
        StringBuilder sql = new StringBuilder();
        sql.append("-- 作品の追加（").append(rows.size()).append("作品）。")
                .append(sourceName).append(" から tools/CsvToMigration.java で生成\n\n");

        // 著者：すでにいる著者はそのまま使う（ON CONFLICT DO NOTHING）
        Map<String, String> authors = new LinkedHashMap<>();
        for (Map<String, String> row : rows) {
            authors.merge(get(row, "author"), get(row, "author_kana"), (a, b) -> a.isEmpty() ? b : a);
        }
        sql.append("INSERT INTO authors (name, name_kana) VALUES\n");
        sql.append(authors.entrySet().stream()
                .map(e -> "    (" + quote(e.getKey()) + ", " + (e.getValue().isEmpty() ? "NULL" : quote(e.getValue())) + ")")
                .collect(Collectors.joining(",\n")));
        sql.append("\nON CONFLICT (name) DO NOTHING;\n\n");

        // 作品：著者名で authors と結合して author_id を引く
        sql.append("INSERT INTO works (slug, title, author_id, opening_text, published_year, difficulty, source_url, masked_words, hints)\n");
        sql.append("SELECT v.slug, v.title, a.id, v.opening_text, v.published_year, v.difficulty, v.source_url, v.masked_words, v.hints\n");
        sql.append("FROM (VALUES\n");
        sql.append(rows.stream().map(CsvToMigration::toValues).collect(Collectors.joining(",\n")));
        sql.append("\n) AS v(slug, title, author_name, opening_text, published_year, difficulty, source_url, masked_words, hints)\n");
        sql.append("JOIN authors a ON a.name = v.author_name;\n");
        return sql.toString();
    }

    static String toValues(Map<String, String> row) {
        String year = get(row, "published_year");
        List<String> hints = new ArrayList<>();
        for (String name : List.of("hint1", "hint2")) {
            if (!get(row, name).isEmpty()) {
                hints.add(get(row, name));
            }
        }
        List<String> masked = Arrays.stream(get(row, "masked_words").split(";"))
                .map(String::strip).filter(s -> !s.isEmpty()).toList();

        return "    (" + quote(get(row, "slug")) + ", " + quote(get(row, "title")) + ", " + quote(get(row, "author")) + ",\n"
                + "     " + quote(get(row, "opening_text")) + ",\n"
                + "     " + (year.isEmpty() ? "NULL" : year) + "::smallint, " + get(row, "difficulty") + "::smallint, "
                + quote(get(row, "source_url")) + ",\n"
                + "     " + array(masked) + ", " + array(hints) + ")";
    }

    static String array(List<String> values) {
        return "ARRAY[" + values.stream().map(CsvToMigration::quote).collect(Collectors.joining(", ")) + "]::text[]";
    }

    /** SQL の文字列にする。' は '' と書く決まり（これをしないと SQL が壊れる） */
    static String quote(String value) {
        return "'" + value.replace("'", "''") + "'";
    }
}

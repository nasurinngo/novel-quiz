# 作品の取り込みツール

作品の CSV から、Flyway のマイグレーション SQL を作ります。

## 使い方

プロジェクトのルートで実行します。

```
java tools/CsvToMigration.java works.csv src/main/resources/db/migration/V7__add_works.sql
```

- 出力ファイルの番号（`V7`）は、`src/main/resources/db/migration` にある一番大きい番号の次にします。
- できた SQL は、アプリを起動したときに Flyway が DB に入れます。
- エラーがあると、SQL は作らずに「何件目の何がおかしいか」を表示します。

## CSV の形式

UTF-8 で保存します（Excel なら「CSV UTF-8（コンマ区切り）」）。1行目は見出しです。`works-template.csv` をコピーして使えます。

| 列 | 必須 | 内容 |
|---|---|---|
| slug | ○ | 解説ページの URL になる名前。英小文字・数字・ハイフン（例: `ningen-shikkaku`） |
| title | ○ | 作品名 |
| author | ○ | 著者名。登録済みの著者と同じ表記なら、その著者に紐づく |
| difficulty | ○ | 1（初級）〜 3（上級） |
| source_url | ○ | 出典の URL |
| opening_text | ○ | 書き出し |
| author_kana | | 著者名のよみ |
| published_year | | 発表年（西暦） |
| hint1, hint2 | | ヒント（書き出しの続き） |
| masked_words | | 伏字にする語。複数あるときは `;` で区切る（作品名は自動で伏字になる） |

- カンマや改行を含む欄は `"…"` で囲みます。欄の中の `"` は `""` と書きます。
- すでに登録されている slug を入れると、アプリの起動時にエラーになります（DB が重複を拒否します）。

-- 不正解の選択肢に混ぜるダミー作品。著作権の保護期間中の作品なので、作品名と著者名だけを持つ（本文は載せない）
CREATE TABLE decoy_works (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title        VARCHAR(200) NOT NULL,
    author_name  VARCHAR(100) NOT NULL,
    UNIQUE (title, author_name)
);

INSERT INTO decoy_works (title, author_name) VALUES
    ('雪国',         '川端康成'),
    ('伊豆の踊子',   '川端康成'),
    ('金閣寺',       '三島由紀夫'),
    ('潮騒',         '三島由紀夫'),
    ('仮面の告白',   '三島由紀夫'),
    ('暗夜行路',     '志賀直哉'),
    ('城の崎にて',   '志賀直哉'),
    ('山椒魚',       '井伏鱒二'),
    ('黒い雨',       '井伏鱒二'),
    ('沈黙',         '遠藤周作'),
    ('砂の女',       '安部公房'),
    ('友情',         '武者小路実篤'),
    ('冥途',         '内田百閒'),
    ('点と線',       '松本清張'),
    ('竜馬がゆく',   '司馬遼太郎'),
    ('しろばんば',   '井上靖');

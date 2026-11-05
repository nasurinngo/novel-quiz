-- 書き出しの中で伏せ字にする語。作品名は自動で伏せるので、それ以外の手がかりになる語を入れる
ALTER TABLE works ADD COLUMN masked_words TEXT[] NOT NULL DEFAULT '{}';

UPDATE works SET masked_words = '{メロス}'   WHERE slug = 'hashire-merosu';
UPDATE works SET masked_words = '{ゴーシュ}' WHERE slug = 'sero-hiki-no-goshu';
UPDATE works SET masked_words = '{Ｄ坂}'     WHERE slug = 'd-zaka-no-satsujin-jiken';
UPDATE works SET masked_words = '{名人}'     WHERE slug = 'meijinden';

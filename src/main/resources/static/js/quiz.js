'use strict';

const el = {
  difficulty: document.getElementById('difficulty'),
  score: document.getElementById('score'),
  opening: document.getElementById('opening'),
  choices: document.getElementById('choices'),
  result: document.getElementById('result'),
  source: document.getElementById('source'),
  next: document.getElementById('next'),
};

const state = {
  token: null,
  answered: false,
  total: 0,
  correct: 0,
  // 出題済みの作品 id。サーバーに送って同じ作品を避けてもらう
  seen: new Set(),
};

async function loadQuestion() {
  state.answered = false;
  el.result.hidden = true;
  el.source.hidden = true;
  el.next.hidden = true;
  el.choices.replaceChildren();
  el.opening.textContent = '読み込み中…';

  const params = new URLSearchParams();
  if (el.difficulty.value) {
    params.set('difficulty', el.difficulty.value);
  }
  if (state.seen.size > 0) {
    params.set('exclude', [...state.seen].join(','));
  }
  try {
    const res = await fetch(`/api/quiz?${params}`);
    if (!res.ok) {
      throw new Error(`HTTP ${res.status}`);
    }
    const question = await res.json();
    state.token = question.token;
    // textContent で入れる（HTML として解釈させない＝XSS 対策）
    el.opening.textContent = question.openingText;
    el.choices.append(...question.choices.map(createChoiceButton));
  } catch (e) {
    el.opening.textContent = '問題を読み込めませんでした。時間をおいて再読み込みしてください。';
  }
}

function createChoiceButton(choice) {
  const button = document.createElement('button');
  button.type = 'button';
  button.className = 'choice';
  button.dataset.workId = choice.workId;

  const title = document.createElement('span');
  title.className = 'choice-title';
  title.textContent = `『${choice.title}』`;

  const author = document.createElement('span');
  author.className = 'choice-author';
  author.textContent = choice.authorName;

  button.append(title, author);
  button.addEventListener('click', () => answer(choice.workId));
  return button;
}

async function answer(workId) {
  // 連打で二重に回答しないように
  if (state.answered) {
    return;
  }
  state.answered = true;
  const buttons = [...el.choices.querySelectorAll('.choice')];
  buttons.forEach((b) => { b.disabled = true; });

  let result;
  try {
    const res = await fetch('/api/quiz/answer', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ token: state.token, workId }),
    });
    if (!res.ok) {
      // サーバー再起動などでトークンが無効になった場合
      showResult('この問題は無効になりました。次の問題へ進んでください。', null);
      return;
    }
    result = await res.json();
  } catch (e) {
    showResult('通信に失敗しました。次の問題へ進んでください。', null);
    return;
  }

  // 出題済みの作品がまた出た＝サーバー側で一巡した。記録をリセットする
  if (state.seen.has(result.answer.workId)) {
    state.seen.clear();
  }
  state.seen.add(result.answer.workId);

  // 伏字を外して原文を見せる
  el.opening.textContent = result.openingText;

  el.source.href = result.sourceUrl;
  el.source.textContent = `『${result.answer.title}』を青空文庫で読む`;
  el.source.hidden = false;

  const answerId = String(result.answer.workId);
  for (const b of buttons) {
    if (b.dataset.workId === answerId) {
      b.classList.add('is-correct');
    } else if (b.dataset.workId === String(workId)) {
      b.classList.add('is-wrong');
    }
  }

  state.total++;
  if (result.correct) {
    state.correct++;
  }
  el.score.textContent = `${state.total}問中 ${state.correct}問正解`;

  const answerLabel = `『${result.answer.title}』（${result.answer.authorName}）`;
  showResult(result.correct ? `正解！ ${answerLabel}` : `残念… 正解は ${answerLabel}`, result.correct);
}

function showResult(message, correct) {
  el.result.textContent = message;
  el.result.classList.toggle('is-correct', correct === true);
  el.result.classList.toggle('is-wrong', correct === false);
  el.result.hidden = false;
  el.next.hidden = false;
  el.next.focus();
}

el.next.addEventListener('click', loadQuestion);
el.difficulty.addEventListener('change', () => {
  // 難易度が変わったら出題範囲も変わるので、記録をリセット
  state.seen.clear();
  loadQuestion();
});

loadQuestion();

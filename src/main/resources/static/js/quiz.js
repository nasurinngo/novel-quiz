'use strict';

const QUESTIONS_PER_SET = 10;

// 正解数の下限と称号（上から順に判定）
const RANKS = [
  { min: 10, title: '文豪' },
  { min: 8, title: '書痴' },
  { min: 5, title: '読書家' },
  { min: 2, title: '積読家' },
  { min: 0, title: '未読の人' },
];

const DIFFICULTY_LABELS = { '': 'すべて', 1: '初級', 2: '中級', 3: '上級' };

const el = {
  home: document.getElementById('home'),
  startScreen: document.getElementById('start-screen'),
  quizScreen: document.getElementById('quiz-screen'),
  resultScreen: document.getElementById('result-screen'),
  difficulty: document.getElementById('difficulty'),
  start: document.getElementById('start'),
  progress: document.getElementById('progress'),
  score: document.getElementById('score'),
  opening: document.getElementById('opening'),
  hint: document.getElementById('hint'),
  choices: document.getElementById('choices'),
  action: document.getElementById('action'),
  result: document.getElementById('result'),
  source: document.getElementById('source'),
  finalScore: document.getElementById('final-score'),
  rank: document.getElementById('rank'),
  history: document.getElementById('history'),
  share: document.getElementById('share'),
  retry: document.getElementById('retry'),
};

// 出題済みとしてサーバーに送る作品 id の上限（QuizController の @Size(max = 100) と合わせる）
const MAX_EXCLUDE = 100;

const state = {
  token: null,
  // action ボタンの役割。'answer'（答える）か 'next'（次へ進む）
  mode: 'answer',
  // 選択中（まだ回答していない）の作品 id
  selectedId: null,
  // この問題のヒント（書き出しの続き）と、表示した数
  hints: [],
  hintsShown: 0,
  // このセットで回答した問題 { correct, answer, sourceUrl, hintsUsed }
  history: [],
  // 出題済みの作品 id。セットをまたいで引き継ぎ、サーバーに送って同じ作品を避けてもらう
  seen: new Set(),
};

function showScreen(screen) {
  for (const s of [el.startScreen, el.quizScreen, el.resultScreen]) {
    s.hidden = (s !== screen);
  }
}

function setAction(mode, label, enabled) {
  state.mode = mode;
  el.action.textContent = label;
  el.action.disabled = !enabled;
}

function startSet() {
  state.history = [];
  showScreen(el.quizScreen);
  loadQuestion();
}

async function loadQuestion() {
  state.selectedId = null;
  state.hints = [];
  state.hintsShown = 0;
  updateHintButton();
  setAction('answer', '答える', false);
  el.result.hidden = true;
  el.source.hidden = true;
  el.choices.replaceChildren();
  el.opening.textContent = '読み込み中…';
  updateStatus();

  const params = new URLSearchParams();
  if (el.difficulty.value) {
    params.set('difficulty', el.difficulty.value);
  }
  if (state.seen.size > 0) {
    // サーバーが受け付けるのは 100 件まで。作品が 100 を超えたら、新しい順に 100 件だけ送る
    params.set('exclude', [...state.seen].slice(-MAX_EXCLUDE).join(','));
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
    state.hints = question.hints;
    updateHintButton();
    el.choices.append(...question.choices.map(createChoiceButton));
  } catch (e) {
    el.opening.textContent = '問題を読み込めませんでした。時間をおいて再読み込みしてください。';
  }
}

function updateStatus() {
  const correct = state.history.filter((h) => h.correct).length;
  el.progress.textContent = `${Math.min(state.history.length + 1, QUESTIONS_PER_SET)} / ${QUESTIONS_PER_SET}問目`;
  el.score.textContent = `${correct}問正解`;
}

function createChoiceButton(choice, index) {
  const button = document.createElement('button');
  button.type = 'button';
  button.className = 'choice';
  button.dataset.workId = choice.workId;

  // キーボードで選ぶときの番号
  const key = document.createElement('span');
  key.className = 'choice-key';
  key.textContent = index + 1;

  const title = document.createElement('span');
  title.className = 'choice-title';
  title.textContent = `『${choice.title}』`;

  const author = document.createElement('span');
  author.className = 'choice-author';
  author.textContent = choice.authorName;

  button.append(key, title, author);
  button.addEventListener('click', () => select(choice.workId));
  return button;
}

// 書き出しの続きを1文ずつ足す
function showHint() {
  if (state.mode !== 'answer' || state.hintsShown >= state.hints.length) {
    return;
  }
  const span = document.createElement('span');
  span.className = 'hint-text';
  span.textContent = `\n${state.hints[state.hintsShown]}`;
  el.opening.append(span);
  state.hintsShown++;
  updateHintButton();
}

// 「ヒント1を見る」→「ヒント2を見る」→「ヒントはここまで」
function updateHintButton() {
  const remaining = state.hintsShown < state.hints.length;
  el.hint.textContent = remaining ? `ヒント${state.hintsShown + 1}を見る` : 'ヒントはここまで';
  el.hint.disabled = !remaining;
}

// 選ぶだけ（回答は「答える」ボタンで）。何度でも選び直せる
function select(workId) {
  state.selectedId = workId;
  for (const b of el.choices.querySelectorAll('.choice')) {
    b.classList.toggle('is-selected', b.dataset.workId === String(workId));
  }
  setAction('answer', '答える', true);
}

async function answer(workId) {
  // 通信中に連打されても二重に回答しないよう、まずボタンを止める
  el.action.disabled = true;
  el.hint.disabled = true;
  const buttons = [...el.choices.querySelectorAll('.choice')];
  buttons.forEach((b) => {
    b.disabled = true;
    b.classList.remove('is-selected');
  });

  let result;
  try {
    const res = await fetch('/api/quiz/answer', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ token: state.token, workId }),
    });
    if (!res.ok) {
      // サーバー再起動などでトークンが無効になった場合。この問題は数えずに出し直す
      showResult('この問題は無効になりました。別の問題を出します。', null, '別の問題へ');
      return;
    }
    result = await res.json();
  } catch (e) {
    showResult('通信に失敗しました。別の問題を出します。', null, '別の問題へ');
    return;
  }

  rememberSeen(result.answer.workId);
  state.history.push({
    correct: result.correct,
    answer: result.answer,
    sourceUrl: result.sourceUrl,
    hintsUsed: state.hintsShown,
  });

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

  const answerLabel = `『${result.answer.title}』（${result.answer.authorName}）`;
  const isLast = state.history.length >= QUESTIONS_PER_SET;
  showResult(
    result.correct ? `正解！ ${answerLabel}` : `残念… 正解は ${answerLabel}`,
    result.correct,
    isLast ? '結果を見る' : '次の問題へ');
  el.score.textContent = `${state.history.filter((h) => h.correct).length}問正解`;
}

function rememberSeen(workId) {
  // 出題済みの作品がまた出た＝サーバー側で一巡した。
  // このセットの作品だけ残して記録をリセットする（同じセット内で重複させないため）
  if (state.seen.has(workId)) {
    state.seen = new Set(state.history.map((h) => h.answer.workId));
  }
  state.seen.add(workId);
}

function showResult(message, correct, nextLabel) {
  el.result.textContent = message;
  el.result.classList.toggle('is-correct', correct === true);
  el.result.classList.toggle('is-wrong', correct === false);
  el.result.hidden = false;
  setAction('next', nextLabel, true);
  el.action.focus();
}

function showFinalResult() {
  const correct = state.history.filter((h) => h.correct).length;
  const rank = RANKS.find((r) => correct >= r.min).title;
  const difficulty = DIFFICULTY_LABELS[el.difficulty.value];
  const hintsUsed = state.history.reduce((sum, h) => sum + h.hintsUsed, 0);
  const hintNote = hintsUsed > 0 ? `（ヒント${hintsUsed}回）` : '';

  el.finalScore.textContent = `${QUESTIONS_PER_SET}問中 ${correct}問正解！${hintNote}`;
  el.rank.textContent = rank;

  el.history.replaceChildren(...state.history.map(createHistoryItem));

  const text = `小説書き出しクイズ【${difficulty}】${QUESTIONS_PER_SET}問中${correct}問正解！${hintNote} 称号：${rank}`;
  const shareParams = new URLSearchParams({
    text,
    url: `${location.origin}/`,
    hashtags: '小説書き出しクイズ',
  });
  el.share.href = `https://twitter.com/intent/tweet?${shareParams}`;

  showScreen(el.resultScreen);
}

function createHistoryItem(h) {
  const li = document.createElement('li');
  li.className = h.correct ? 'is-correct' : 'is-wrong';

  const mark = document.createElement('span');
  mark.className = 'history-mark';
  mark.textContent = h.correct ? '○' : '×';

  const link = document.createElement('a');
  link.href = h.sourceUrl;
  link.target = '_blank';
  link.rel = 'noopener';
  link.textContent = `『${h.answer.title}』`;

  const author = document.createElement('span');
  author.className = 'history-author';
  author.textContent = h.answer.authorName;

  li.append(mark, link, author);
  if (h.hintsUsed > 0) {
    const hint = document.createElement('span');
    hint.className = 'history-author';
    hint.textContent = `ヒント${h.hintsUsed}`;
    li.append(hint);
  }
  return li;
}

el.start.addEventListener('click', startSet);

el.hint.addEventListener('click', showHint);

el.action.addEventListener('click', () => {
  if (state.mode === 'answer') {
    if (state.selectedId !== null) {
      answer(state.selectedId);
    }
  } else if (state.history.length >= QUESTIONS_PER_SET) {
    showFinalResult();
  } else {
    loadQuestion();
  }
});

el.retry.addEventListener('click', () => showScreen(el.startScreen));

// タイトルを押すとスタート画面へ。再読み込みせずに切り替えるので、出題済みの記録は残る
el.home.addEventListener('click', (e) => {
  e.preventDefault();
  showScreen(el.startScreen);
});

// キーボード操作：1〜4 で選択、H でヒント、Enter で「答える／次へ」
document.addEventListener('keydown', (e) => {
  if (el.quizScreen.hidden || e.isComposing || e.ctrlKey || e.altKey || e.metaKey) {
    return;
  }
  if (e.key === 'Enter') {
    // ボタンにフォーカスがあると Enter で二重にクリックされるので、標準の動作は止める
    e.preventDefault();
    if (!el.action.disabled) {
      el.action.click();
    }
    return;
  }
  if (e.key === 'h' || e.key === 'H') {
    showHint();
    return;
  }
  const index = Number(e.key) - 1;
  const buttons = el.choices.querySelectorAll('.choice');
  if (state.mode === 'answer' && index >= 0 && index < buttons.length && !buttons[index].disabled) {
    buttons[index].click();
  }
});

el.difficulty.addEventListener('change', () => {
  // 難易度が変わったら出題範囲も変わるので、記録をリセット
  state.seen.clear();
});

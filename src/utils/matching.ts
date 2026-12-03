import { CategoryFilter, Difficulty, QuoteItem } from '../types/game';

const LEADING_ARTICLES = /^(the|a|an)\s+/i;

export function normalizeText(raw: string): string {
  return raw
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/['’`]/g, '')
    .replace(/&/g, ' and ')
    .replace(/[^a-z0-9\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
    .replace(LEADING_ARTICLES, '')
    .trim();
}

function levenshtein(a: string, b: string): number {
  const m = a.length;
  const n = b.length;
  if (m === 0) return n;
  if (n === 0) return m;
  const dp: number[][] = Array.from({ length: m + 1 }, () => Array(n + 1).fill(0));
  for (let i = 0; i <= m; i++) dp[i][0] = i;
  for (let j = 0; j <= n; j++) dp[0][j] = j;
  for (let i = 1; i <= m; i++) {
    for (let j = 1; j <= n; j++) {
      const cost = a[i - 1] === b[j - 1] ? 0 : 1;
      dp[i][j] = Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost);
    }
  }
  return dp[m][n];
}

function matchesTarget(guessRaw: string, candidatesRaw: string[], difficulty: Difficulty, allowTokenMatch: boolean): boolean {
  const guess = normalizeText(guessRaw);
  if (!guess || guess.length < 2) return false;

  const maxTypoRatio = difficulty === 'Easy' ? 0.22 : difficulty === 'Medium' ? 0.14 : difficulty === 'Hard' ? 0.08 : 0;

  for (const candidateRaw of candidatesRaw) {
    const candidate = normalizeText(candidateRaw);
    if (!candidate) continue;

    if (guess === candidate) return true;

    // Prefix / contained token match for Easy mode (e.g. "Ross" for "Ross Geller")
    if (allowTokenMatch && difficulty === 'Easy') {
      const tokens = candidate.split(' ').filter((t) => t.length >= 3);
      if (tokens.some((tok) => tok === guess)) return true;
    }

    // Fuzzy edit tolerance for minor spelling slips
    const dist = levenshtein(guess, candidate);
    const maxAllowed = Math.min(2, Math.floor(candidate.length * maxTypoRatio));
    if (candidate.length >= 4 && dist <= maxAllowed) {
      return true;
    }
  }

  return false;
}

export function evaluateQuoteGuess(
  quote: QuoteItem,
  guessedShow: string,
  guessedCharacter: string,
  difficulty: Difficulty,
  guessedContext = ''
): { showCorrect: boolean; characterCorrect: boolean; bonusEarned: boolean } {
  const showCandidates = [quote.show, ...(quote.showAliases ?? [])];
  const characterCandidates = [quote.character, ...(quote.characterAliases ?? [])];

  const showCorrect = matchesTarget(guessedShow, showCandidates, difficulty, false);
  const characterCorrect = matchesTarget(guessedCharacter, characterCandidates, difficulty, true);

  let bonusEarned = false;
  if (quote.contextLine && guessedContext.trim().length >= 4) {
    const normContext = normalizeText(quote.contextLine);
    const normGuess = normalizeText(guessedContext);
    if (normGuess.length >= 4 && (normContext.includes(normGuess) || levenshtein(normGuess, normContext) <= 3)) {
      bonusEarned = true;
    }
  }

  return { showCorrect, characterCorrect, bonusEarned };
}

export function filterQuotesByCategory(quotes: QuoteItem[], filter: CategoryFilter): QuoteItem[] {
  if (filter === 'All') return quotes;
  if (filter === 'Movies') return quotes.filter((q) => q.category === 'Movies');
  if (filter === 'Television') return quotes.filter((q) => q.category === 'Television');
  return quotes.filter((q) => q.subCategory === filter);
}

function seededRandom(seed: number): () => number {
  let s = seed % 2147483647;
  if (s <= 0) s += 2147483646;
  return () => {
    s = (s * 16807) % 2147483647;
    return (s - 1) / 2147483646;
  };
}

export function shuffleWithSeed<T>(items: T[], seed?: number): T[] {
  const arr = [...items];
  const rand = seed !== undefined ? seededRandom(seed) : Math.random;
  for (let i = arr.length - 1; i > 0; i--) {
    const j = Math.floor(rand() * (i + 1));
    [arr[i], arr[j]] = [arr[j], arr[i]];
  }
  return arr;
}

const DIFFICULTY_RANK: Record<Difficulty, number> = {
  Easy: 0,
  Medium: 1,
  Hard: 2,
  Showstopper: 3,
};

export function buildPlayableDeck(
  allQuotes: QuoteItem[],
  categoryFilter: CategoryFilter,
  difficulty: Difficulty
): QuoteItem[] {
  const categoryMatches = filterQuotesByCategory(allQuotes, categoryFilter);
  const pool = categoryMatches.length > 0 ? categoryMatches : allQuotes;

  const targetRank = DIFFICULTY_RANK[difficulty];
  const primary = shuffleWithSeed(pool.filter((q) => DIFFICULTY_RANK[q.difficulty] === targetRank));
  const nearby = shuffleWithSeed(
    pool.filter((q) => Math.abs(DIFFICULTY_RANK[q.difficulty] - targetRank) === 1)
  );
  const remaining = shuffleWithSeed(
    pool.filter((q) => Math.abs(DIFFICULTY_RANK[q.difficulty] - targetRank) > 1)
  );

  return [...primary, ...nearby, ...remaining];
}

export function getTodayKey(): string {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function getDailyDeck(allQuotes: QuoteItem[], count = 25): QuoteItem[] {
  const key = getTodayKey().replace(/-/g, '');
  const seed = Number(key) || 20261202;
  return shuffleWithSeed(allQuotes, seed).slice(0, Math.min(count, allQuotes.length));
}

export function getInitialsHint(text: string): string {
  return text
    .split(/\s+/)
    .map((word) => {
      if (word.length <= 1) return word;
      return `${word[0]}${'_'.repeat(Math.min(4, word.length - 1))}`;
    })
    .join(' ');
}

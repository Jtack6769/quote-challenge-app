import { AchievementDef, LeaderboardEntry, QuoteItem } from '../types/game';

const CUSTOM_QUOTES_KEY = 'qc_custom_quotes_v1';
const LEADERBOARD_KEY = 'qc_leaderboard_v1';
const ACHIEVEMENTS_KEY = 'qc_achievements_v1';
const DAILY_RESULT_KEY = 'qc_daily_completed_v1';

export const ACHIEVEMENTS: AchievementDef[] = [
  {
    id: 'first-spotlight',
    title: 'First Spotlight',
    subtitle: 'Opening Night',
    description: 'Complete your first Quote Challenge match.',
    emblemType: 'spotlight',
  },
  {
    id: 'century-club',
    title: 'Century Club',
    subtitle: '100+ Points',
    description: 'Reach 100 points in a single match.',
    emblemType: 'century',
  },
  {
    id: 'grand-marquee',
    title: 'Grand Marquee',
    subtitle: '500 Points',
    description: 'Win a full 500-point Showstopper marathon.',
    emblemType: 'marquee',
  },
  {
    id: 'hot-streak',
    title: 'On a Roll',
    subtitle: '5x Streak',
    description: 'Answer 5 consecutive quotes completely right.',
    emblemType: 'streak',
  },
  {
    id: 'cinema-buff',
    title: 'Silver Screen Legend',
    subtitle: 'Movies Master',
    description: 'Correctly identify 5 movie quotes.',
    emblemType: 'cinema',
  },
  {
    id: 'sitcom-scholar',
    title: 'Laugh Track Scholar',
    subtitle: 'Sitcoms Master',
    description: 'Correctly identify 5 sitcom quotes.',
    emblemType: 'sitcom',
  },
  {
    id: 'daytime-detective',
    title: 'Daytime Regular',
    subtitle: 'Daytime TV',
    description: 'Correctly identify 3 daytime television quotes.',
    emblemType: 'daytime',
  },
  {
    id: 'cartoon-connoisseur',
    title: 'Saturday Morning',
    subtitle: 'Cartoons Master',
    description: 'Correctly identify 5 cartoon quotes.',
    emblemType: 'cartoon',
  },
];

export function loadCustomQuotes(): QuoteItem[] {
  try {
    const raw = localStorage.getItem(CUSTOM_QUOTES_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function saveCustomQuotes(quotes: QuoteItem[]): void {
  try {
    localStorage.setItem(CUSTOM_QUOTES_KEY, JSON.stringify(quotes));
  } catch {
    // ignore storage quota errors
  }
}

export function loadLeaderboard(): LeaderboardEntry[] {
  try {
    const raw = localStorage.getItem(LEADERBOARD_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function recordLeaderboardEntry(entry: LeaderboardEntry): LeaderboardEntry[] {
  const current = loadLeaderboard();
  const updated = [...current, entry]
    .sort((a, b) => b.score - a.score || b.accuracy - a.accuracy)
    .slice(0, 10);
  try {
    localStorage.setItem(LEADERBOARD_KEY, JSON.stringify(updated));
  } catch {
    // ignore
  }
  return updated;
}

export function loadUnlockedAchievements(): string[] {
  try {
    const raw = localStorage.getItem(ACHIEVEMENTS_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function unlockAchievements(ids: string[]): string[] {
  const existing = new Set(loadUnlockedAchievements());
  ids.forEach((id) => existing.add(id));
  const next = Array.from(existing);
  try {
    localStorage.setItem(ACHIEVEMENTS_KEY, JSON.stringify(next));
  } catch {
    // ignore
  }
  return next;
}

export function getDailyCompletion(dateKey: string): { score: number; accuracy: number } | null {
  try {
    const raw = localStorage.getItem(DAILY_RESULT_KEY);
    if (!raw) return null;
    const map = JSON.parse(raw) as Record<string, { score: number; accuracy: number }>;
    return map[dateKey] ?? null;
  } catch {
    return null;
  }
}

export function saveDailyCompletion(dateKey: string, score: number, accuracy: number): void {
  try {
    const raw = localStorage.getItem(DAILY_RESULT_KEY);
    const map = raw ? (JSON.parse(raw) as Record<string, { score: number; accuracy: number }>) : {};
    map[dateKey] = { score, accuracy };
    localStorage.setItem(DAILY_RESULT_KEY, JSON.stringify(map));
  } catch {
    // ignore
  }
}

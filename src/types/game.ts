export type MainCategory = 'All' | 'Movies' | 'Television';

export type SubCategory = 'Movies' | 'Sitcoms' | 'Daytime TV' | 'Cartoons' | 'Drama & Sci-Fi';

export type CategoryFilter =
  | 'All'
  | 'Movies'
  | 'Television'
  | 'Sitcoms'
  | 'Daytime TV'
  | 'Cartoons'
  | 'Drama & Sci-Fi';

export type Difficulty = 'Easy' | 'Medium' | 'Hard' | 'Showstopper';

export type GameMode = 'solo' | 'duel' | 'daily';

export type ScoringMode = 'standard' | 'classic';

export type GameScreen = 'TITLE_MENU' | 'PLAYING' | 'PAUSED' | 'GAME_OVER';

export interface QuoteItem {
  id: string;
  quote: string;
  category: 'Movies' | 'Television';
  subCategory: SubCategory;
  show: string;
  showAliases?: string[];
  character: string;
  characterAliases?: string[];
  year: string;
  difficulty: Difficulty;
  contextLine?: string;
  isCustom?: boolean;
}

export interface PlayerConfig {
  id: 1 | 2;
  name: string;
}

export interface PlayerState {
  id: 1 | 2;
  name: string;
  score: number;
  correctCount: number;
  partialCount: number;
  streak: number;
  bestStreak: number;
}

export interface RoundRecord {
  roundNumber: number;
  quote: QuoteItem;
  answeredBy: 1 | 2 | null;
  guessedShow: string;
  guessedCharacter: string;
  showCorrect: boolean;
  characterCorrect: boolean;
  bonusEarned: boolean;
  pointsAwarded: number;
  outcome: 'full' | 'partial' | 'missed' | 'skipped' | 'timeout';
  timeRemaining: number;
}

export interface MatchConfig {
  mode: GameMode;
  categoryFilter: CategoryFilter;
  difficulty: Difficulty;
  scoringMode: ScoringMode;
  targetScore: number; // 100 to 500
  player1Name: string;
  player2Name: string;
  maxRounds: number; // e.g., 25 for Daily, or open until target score reached
}

export interface LeaderboardEntry {
  id: string;
  playerName: string;
  mode: GameMode;
  difficulty: Difficulty;
  score: number;
  targetScore: number;
  correctLines: number;
  totalLines: number;
  accuracy: number;
  dateIso: string;
}

export interface AchievementDef {
  id: string;
  title: string;
  subtitle: string;
  description: string;
  emblemType: 'spotlight' | 'century' | 'marquee' | 'sitcom' | 'cartoon' | 'daytime' | 'cinema' | 'streak';
}

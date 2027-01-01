import React, { useState } from 'react';
import { Volume2, VolumeX, Trophy, PlusCircle, Award, Calendar, User, Users } from 'lucide-react';
import {
  CategoryFilter,
  Difficulty,
  GameMode,
  MatchConfig,
  QuoteItem,
  ScoringMode,
} from '../types/game';
import { filterQuotesByCategory, getTodayKey } from '../utils/matching';
import { getDailyCompletion } from '../utils/storage';

interface TitleScreenProps {
  config: MatchConfig;
  allQuotes: QuoteItem[];
  customCount: number;
  unlockedCount: number;
  totalAchievements: number;
  muted: boolean;
  onToggleMute: () => void;
  onChangeConfig: (next: Partial<MatchConfig>) => void;
  onStartGame: (overrideMode?: GameMode) => void;
  onOpenLeaderboard: () => void;
  onOpenStudio: () => void;
  onOpenAchievements: () => void;
}

const DIFFICULTY_DEFAULT_TARGET: Record<Difficulty, number> = {
  Easy: 100,
  Medium: 200,
  Hard: 350,
  Showstopper: 500,
};

const TARGET_SCORES = [100, 200, 300, 400, 500];

const CATEGORY_OPTIONS: { value: CategoryFilter; label: string }[] = [
  { value: 'All', label: 'All Movies & Television' },
  { value: 'Movies', label: '1. Movies Only' },
  { value: 'Television', label: '2. All Television' },
  { value: 'Sitcoms', label: 'TV · Sitcoms' },
  { value: 'Daytime TV', label: 'TV · Daytime Television' },
  { value: 'Cartoons', label: 'TV · Cartoons' },
  { value: 'Drama & Sci-Fi', label: 'TV · Drama & Sci-Fi' },
];

export const TitleScreen: React.FC<TitleScreenProps> = ({
  config,
  allQuotes,
  customCount,
  unlockedCount,
  totalAchievements,
  muted,
  onToggleMute,
  onChangeConfig,
  onStartGame,
  onOpenLeaderboard,
  onOpenStudio,
  onOpenAchievements,
}) => {
  const playableCount = filterQuotesByCategory(allQuotes, config.categoryFilter).length;
  const todayDaily = getDailyCompletion(getTodayKey());
  const [iconFailed, setIconFailed] = useState(false);

  const handleDifficultyChange = (diff: Difficulty) => {
    onChangeConfig({
      difficulty: diff,
      targetScore: DIFFICULTY_DEFAULT_TARGET[diff],
    });
  };

  const renderIconPicture = (sizeClass: string) =>
    iconFailed ? (
      <svg viewBox="0 0 64 64" className={`${sizeClass} shrink-0 rounded-xl border border-[#D4A843]/45 bg-[#141218]`} aria-hidden="true">
        <rect x="4" y="4" width="56" height="56" rx="10" fill="#141218" stroke="#D4A843" strokeWidth="2" />
        <circle cx="32" cy="28" r="13" fill="#E11D48" fillOpacity="0.25" stroke="#E5B84B" strokeWidth="1.8" />
        <path d="M32 18 L34.5 24.5 L41.5 24.5 L36 28.5 L38 35.5 L32 31.5 L26 35.5 L28 28.5 L22.5 24.5 L29.5 24.5 Z" fill="#F5D77F" />
        <line x1="16" y1="48" x2="48" y2="48" stroke="#D4A843" strokeWidth="1.5" />
      </svg>
    ) : (
      <img
        src={`${import.meta.env.BASE_URL}src/assets/images/quote_challenge_icon_1796288582465.jpg`}
        alt="Quote Challenge theater spotlight emblem"
        referrerPolicy="no-referrer"
        onError={() => setIconFailed(true)}
        className={`${sizeClass} shrink-0 rounded-xl border border-[#D4A843]/50 object-cover shadow-[0_0_20px_rgba(229,184,75,0.18)]`}
      />
    );

  return (
    <div className="relative z-10 flex min-h-screen w-full flex-col justify-between px-6 py-6 md:px-12 md:py-8">
      {/* Top minimal utility strip (no website navbar, strictly game tools) */}
      <div className="mx-auto flex w-full max-w-6xl items-center justify-between gap-4">
        <div className="flex items-center gap-3 text-xs tracking-wide text-[#B8B0A0]">
          {renderIconPicture('h-9 w-9')}
          <span>{allQuotes.length} Playable Quotes</span>
          <span aria-hidden="true">·</span>
          <span>{customCount} Custom</span>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={onOpenLeaderboard}
            className="inline-flex h-10 items-center gap-2 rounded-lg border border-[#D4A843]/25 bg-[#141218]/90 px-3.5 text-xs font-medium text-[#EDE7DA] transition-colors hover:border-[#D4A843]/60 hover:bg-[#1C1922] focus-visible:outline-2 focus-visible:outline-[#E5B84B] whitespace-nowrap shrink-0"
          >
            <Trophy className="h-3.5 w-3.5 text-[#E5B84B]" />
            <span>Top 10</span>
          </button>
          <button
            type="button"
            onClick={onOpenStudio}
            className="inline-flex h-10 items-center gap-2 rounded-lg border border-[#D4A843]/25 bg-[#141218]/90 px-3.5 text-xs font-medium text-[#EDE7DA] transition-colors hover:border-[#D4A843]/60 hover:bg-[#1C1922] focus-visible:outline-2 focus-visible:outline-[#E5B84B] whitespace-nowrap shrink-0"
          >
            <PlusCircle className="h-3.5 w-3.5 text-rose-400" />
            <span>Quote Studio</span>
          </button>
          <button
            type="button"
            onClick={onOpenAchievements}
            className="inline-flex h-10 items-center gap-2 rounded-lg border border-[#D4A843]/25 bg-[#141218]/90 px-3.5 text-xs font-medium text-[#EDE7DA] transition-colors hover:border-[#D4A843]/60 hover:bg-[#1C1922] focus-visible:outline-2 focus-visible:outline-[#E5B84B] whitespace-nowrap shrink-0"
          >
            <Award className="h-3.5 w-3.5 text-[#E5B84B]" />
            <span>
              Trophies ({unlockedCount}/{totalAchievements})
            </span>
          </button>
          <button
            type="button"
            onClick={onToggleMute}
            aria-label={muted ? 'Unmute sound effects' : 'Mute sound effects'}
            className="inline-flex h-10 w-10 items-center justify-center rounded-lg border border-[#D4A843]/25 bg-[#141218]/90 text-[#EDE7DA] transition-colors hover:border-[#D4A843]/60 hover:bg-[#1C1922] focus-visible:outline-2 focus-visible:outline-[#E5B84B] shrink-0"
          >
            {muted ? <VolumeX className="h-4 w-4 text-rose-400" /> : <Volume2 className="h-4 w-4 text-[#E5B84B]" />}
          </button>
        </div>
      </div>

      {/* Main Stage Grid */}
      <main className="mx-auto my-auto grid w-full max-w-6xl grid-cols-1 items-center gap-10 py-6 lg:grid-cols-12 lg:gap-12">
        {/* Left Hero Column: Marquee Title Lockup + Ticket Doors */}
        <section className="flex flex-col justify-center lg:col-span-7">
          {/* Bespoke inline SVG Title Lockup + Emblem Icon Picture */}
          <div className="mb-5 flex items-center gap-4">
            {renderIconPicture('h-24 w-24 sm:h-28 sm:w-28')}
            <svg
              viewBox="0 0 620 148"
              className="w-full max-w-lg"
              role="img"
              aria-label="Quote Challenge"
            >
              <defs>
                <linearGradient id="brassStroke" x1="0" y1="0" x2="1" y2="1">
                  <stop offset="0%" stopColor="#F5D77F" />
                  <stop offset="50%" stopColor="#D4A843" />
                  <stop offset="100%" stopColor="#9C7522" />
                </linearGradient>
                <linearGradient id="crimsonMarquee" x1="0" y1="0" x2="1" y2="0">
                  <stop offset="0%" stopColor="#FB7185" />
                  <stop offset="55%" stopColor="#E11D48" />
                  <stop offset="100%" stopColor="#BE123C" />
                </linearGradient>
              </defs>

              {/* Marquee outer plaque */}
              <rect
                x="4"
                y="6"
                width="612"
                height="136"
                rx="14"
                fill="#141218"
                fillOpacity="0.88"
                stroke="url(#brassStroke)"
                strokeWidth="2"
              />
              <rect
                x="12"
                y="14"
                width="596"
                height="120"
                rx="10"
                fill="none"
                stroke="#D4A843"
                strokeOpacity="0.28"
                strokeWidth="1"
              />

              {/* Marquee corner bulbs */}
              <circle cx="24" cy="26" r="3" fill="#F5D77F" />
              <circle cx="596" cy="26" r="3" fill="#F5D77F" />
              <circle cx="24" cy="122" r="3" fill="#F5D77F" />
              <circle cx="596" cy="122" r="3" fill="#F5D77F" />

              <text
                x="310"
                y="40"
                textAnchor="middle"
                fill="#E5B84B"
                fontSize="12"
                fontWeight="600"
                letterSpacing="5"
                fontFamily="Plus Jakarta Sans, sans-serif"
              >
                THE GRAND STAGE
              </text>

              <text
                x="310"
                y="96"
                textAnchor="middle"
                fill="url(#crimsonMarquee)"
                fontSize="52"
                fontWeight="700"
                letterSpacing="2"
                fontFamily="Playfair Display, Georgia, serif"
              >
                Quote Challenge
              </text>

              <line x1="90" y1="114" x2="255" y2="114" stroke="#D4A843" strokeOpacity="0.45" strokeWidth="1" />
              <polygon points="310,108 315,114 310,120 305,114" fill="#E5B84B" />
              <line x1="365" y1="114" x2="530" y2="114" stroke="#D4A843" strokeOpacity="0.45" strokeWidth="1" />
            </svg>
          </div>

          <h1 className="sr-only">Quote Challenge</h1>
          <p className="max-w-xl text-balance text-lg leading-relaxed text-[#E2DDD2] md:text-xl">
            One iconic line from movies or television. Sixty seconds to name both the show and the character for{' '}
            <span className="font-semibold text-[#F5D77F]">10 points</span>—first player to{' '}
            <span className="font-semibold text-[#F5D77F]">100–500 points</span> takes the spotlight.
          </p>

          {/* Interactive Stage Ticket Doors */}
          <div className="mt-8 grid grid-cols-1 gap-3.5 sm:grid-cols-3">
            <button
              type="button"
              onClick={() => onChangeConfig({ mode: 'solo', maxRounds: 0 })}
              className={`group flex flex-col justify-between rounded-xl border p-4 text-left transition-all duration-150 focus-visible:outline-2 focus-visible:outline-[#E5B84B] ${
                config.mode === 'solo'
                  ? 'border-rose-500 bg-[#1E151B] shadow-[0_0_24px_rgba(225,29,72,0.18)]'
                  : 'border-[#D4A843]/25 bg-[#141218]/90 hover:border-[#D4A843]/55 hover:bg-[#1A1720]'
              }`}
            >
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-semibold tracking-widest text-[#E5B84B]">ADMIT ONE</span>
                <User className={`h-4 w-4 ${config.mode === 'solo' ? 'text-rose-400' : 'text-[#A79E8D]'}`} />
              </div>
              <div className="mt-3">
                <div className="text-base font-semibold text-[#F5F2EB]">One Player</div>
                <div className="mt-0.5 text-xs text-[#A79E8D]">Solo race to target score</div>
              </div>
            </button>

            <button
              type="button"
              onClick={() => onChangeConfig({ mode: 'duel', maxRounds: 0 })}
              className={`group flex flex-col justify-between rounded-xl border p-4 text-left transition-all duration-150 focus-visible:outline-2 focus-visible:outline-[#E5B84B] ${
                config.mode === 'duel'
                  ? 'border-rose-500 bg-[#1E151B] shadow-[0_0_24px_rgba(225,29,72,0.18)]'
                  : 'border-[#D4A843]/25 bg-[#141218]/90 hover:border-[#D4A843]/55 hover:bg-[#1A1720]'
              }`}
            >
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-semibold tracking-widest text-[#E5B84B]">ADMIT TWO</span>
                <Users className={`h-4 w-4 ${config.mode === 'duel' ? 'text-rose-400' : 'text-[#A79E8D]'}`} />
              </div>
              <div className="mt-3">
                <div className="text-base font-semibold text-[#F5F2EB]">Two Players</div>
                <div className="mt-0.5 text-xs text-[#A79E8D]">Head-to-head buzzer duel</div>
              </div>
            </button>

            <button
              type="button"
              onClick={() => onStartGame('daily')}
              className={`group flex flex-col justify-between rounded-xl border p-4 text-left transition-all duration-150 focus-visible:outline-2 focus-visible:outline-[#E5B84B] ${
                config.mode === 'daily'
                  ? 'border-rose-500 bg-[#1E151B]'
                  : 'border-[#D4A843]/25 bg-[#141218]/90 hover:border-[#E5B84B]/65 hover:bg-[#1A1720]'
              }`}
            >
              <div className="flex items-center justify-between">
                <span className="text-[11px] font-semibold tracking-widest text-[#E5B84B]">DAILY · 25</span>
                <Calendar className="h-4 w-4 text-[#E5B84B]" />
              </div>
              <div className="mt-3">
                <div className="text-base font-semibold text-[#F5F2EB]">Daily Matinee</div>
                <div className="mt-0.5 text-xs text-[#A79E8D]">
                  {todayDaily ? `Today: ${todayDaily.score} pts (${todayDaily.accuracy}%)` : '25 seeded lines today'}
                </div>
              </div>
            </button>
          </div>

          {/* Curated SVG Spotlight Poster Preview (Zero broken img tags) */}
          <div className="mt-6 flex items-center gap-4 rounded-xl border border-[#D4A843]/20 bg-[#141218]/80 p-4">
            <svg viewBox="0 0 84 108" className="h-20 w-16 shrink-0" aria-hidden="true">
              <rect x="2" y="2" width="80" height="104" rx="6" fill="#0E0C12" stroke="#D4A843" strokeWidth="1.5" />
              <rect x="7" y="7" width="70" height="94" rx="4" fill="none" stroke="#D4A843" strokeOpacity="0.35" strokeWidth="0.75" />
              <circle cx="42" cy="40" r="18" fill="#E11D48" fillOpacity="0.18" stroke="#E5B84B" strokeWidth="1.2" />
              <path d="M42 25 L45 34 L54 34 L47 40 L49 49 L42 44 L35 49 L37 40 L30 34 L39 34 Z" fill="#E5B84B" />
              <line x1="18" y1="70" x2="66" y2="70" stroke="#D4A843" strokeOpacity="0.45" strokeWidth="1" />
              <text x="42" y="84" textAnchor="middle" fill="#F5F2EB" fontSize="8" fontWeight="600" letterSpacing="1">
                SPOTLIGHT
              </text>
              <text x="42" y="94" textAnchor="middle" fill="#A79E8D" fontSize="6.5" letterSpacing="0.8">
                ARCHIVE
              </text>
            </svg>
            <div className="min-w-0">
              <div className="text-xs text-[#E5B84B]">
                Featured Categories · Movies, Sitcoms, Daytime TV, Cartoons
              </div>
              <p className="mt-1 font-display text-base italic text-[#F5F2EB]">
                &ldquo;Here&rsquo;s looking at you, kid.&rdquo;
              </p>
              <div className="mt-1 text-xs text-[#A79E8D]">
                1 minute per line · 10 points for show + character · Win at 100 to 500 points
              </div>
            </div>
          </div>
        </section>

        {/* Right Setup Panel */}
        <section className="lg:col-span-5">
          <div className="rounded-2xl border border-[#D4A843]/30 bg-[#141218]/95 p-6 shadow-2xl">
            <div className="flex items-baseline justify-between border-b border-[#D4A843]/15 pb-4">
              <h2 className="font-display text-2xl font-semibold text-[#F5F2EB]">Stage Setup</h2>
              <span className="text-xs text-[#B8B0A0] tabular-nums">{playableCount} quotes ready</span>
            </div>

            <div className="mt-5 space-y-4">
              {/* Player Names */}
              <div className={`grid gap-3 ${config.mode === 'duel' ? 'grid-cols-2' : 'grid-cols-1'}`}>
                <div>
                  <label htmlFor="p1-name" className="mb-1.5 block text-xs font-medium text-rose-300">
                    {config.mode === 'duel' ? 'Player 1 (Key A)' : 'Player Name'}
                  </label>
                  <input
                    id="p1-name"
                    type="text"
                    maxLength={24}
                    value={config.player1Name}
                    onChange={(e) => onChangeConfig({ player1Name: e.target.value })}
                    placeholder="Captain"
                    className="h-11 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3.5 text-sm text-[#F5F2EB] placeholder-[#6E675C] focus:border-[#E5B84B] focus:outline-none"
                  />
                </div>
                {config.mode === 'duel' && (
                  <div>
                    <label htmlFor="p2-name" className="mb-1.5 block text-xs font-medium text-[#E5B84B]">
                      Player 2 (Key L)
                    </label>
                    <input
                      id="p2-name"
                      type="text"
                      maxLength={24}
                      value={config.player2Name}
                      onChange={(e) => onChangeConfig({ player2Name: e.target.value })}
                      placeholder="Challenger"
                      className="h-11 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3.5 text-sm text-[#F5F2EB] placeholder-[#6E675C] focus:border-[#E5B84B] focus:outline-none"
                    />
                  </div>
                )}
              </div>

              {/* Category */}
              <div>
                <label htmlFor="category-select" className="mb-1.5 block text-xs font-medium text-rose-300">
                  Category
                </label>
                <select
                  id="category-select"
                  value={config.categoryFilter}
                  onChange={(e) => onChangeConfig({ categoryFilter: e.target.value as CategoryFilter })}
                  className="h-11 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3.5 text-sm text-[#F5F2EB] focus:border-[#E5B84B] focus:outline-none"
                >
                  {CATEGORY_OPTIONS.map((opt) => (
                    <option key={opt.value} value={opt.value}>
                      {opt.label}
                    </option>
                  ))}
                </select>
              </div>

              {/* Difficulty & Winning Score */}
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label htmlFor="difficulty-select" className="mb-1.5 block text-xs font-medium text-rose-300">
                    Difficulty
                  </label>
                  <select
                    id="difficulty-select"
                    value={config.difficulty}
                    onChange={(e) => handleDifficultyChange(e.target.value as Difficulty)}
                    className="h-11 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3.5 text-sm text-[#F5F2EB] focus:border-[#E5B84B] focus:outline-none"
                  >
                    <option value="Easy">Easy (100 pts)</option>
                    <option value="Medium">Medium (200 pts)</option>
                    <option value="Hard">Hard (350 pts)</option>
                    <option value="Showstopper">Showstopper (500 pts)</option>
                  </select>
                </div>

                <div>
                  <label htmlFor="target-select" className="mb-1.5 block text-xs font-medium text-rose-300">
                    Winning Score
                  </label>
                  <select
                    id="target-select"
                    value={config.targetScore}
                    onChange={(e) => onChangeConfig({ targetScore: Number(e.target.value) })}
                    className="h-11 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3.5 text-sm text-[#F5F2EB] tabular-nums focus:border-[#E5B84B] focus:outline-none"
                  >
                    {TARGET_SCORES.map((pts) => (
                      <option key={pts} value={pts}>
                        {pts} points
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              {/* Scoring Rule */}
              <div>
                <label htmlFor="scoring-select" className="mb-1.5 block text-xs font-medium text-rose-300">
                  Scoring
                </label>
                <select
                  id="scoring-select"
                  value={config.scoringMode}
                  onChange={(e) => onChangeConfig({ scoringMode: e.target.value as ScoringMode })}
                  className="h-11 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3.5 text-sm text-[#F5F2EB] focus:border-[#E5B84B] focus:outline-none"
                >
                  <option value="standard">Standard · 10 pts for both answers</option>
                  <option value="classic">Classic · 5 pts per correct answer</option>
                </select>
              </div>

              <button
                type="button"
                onClick={() => onStartGame()}
                className="mt-2 h-12 w-full rounded-xl bg-rose-600 px-6 text-sm font-semibold tracking-wider text-white transition-all duration-150 hover:bg-rose-500 active:scale-[0.99] focus-visible:outline-2 focus-visible:outline-[#E5B84B]"
              >
                Start Show
              </button>

              <p className="text-xs leading-relaxed text-[#A79E8D]">
                60 seconds per quote. Easy accepts character first names and slight typos. Supplying the optional line
                before or after adds +1 bonus point.
              </p>
            </div>
          </div>
        </section>
      </main>

      {/* Single flat control-hint line */}
      <footer className="mx-auto flex w-full max-w-6xl items-center justify-center border-t border-[#D4A843]/15 pt-4 text-xs text-[#9C9484]">
        <span>Enter Start · A / L Player Buzzers · Esc Pause · M Mute</span>
      </footer>
    </div>
  );
};

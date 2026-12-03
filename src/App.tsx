import { useCallback, useEffect, useMemo, useState } from 'react';
import { MarqueeBackdrop } from './components/MarqueeBackdrop';
import { TitleScreen } from './components/TitleScreen';
import { GamePlayView } from './components/GamePlayView';
import { EndModal, PauseModal } from './components/PauseAndEndModals';
import { AchievementsModal, LeaderboardModal, QuoteStudioModal } from './components/UtilityModals';
import { BUILTIN_QUOTES } from './data/quotes';
import {
  GameMode,
  GameScreen,
  LeaderboardEntry,
  MatchConfig,
  PlayerState,
  QuoteItem,
  RoundRecord,
} from './types/game';
import { buildPlayableDeck, getDailyDeck, getTodayKey } from './utils/matching';
import { soundEngine } from './utils/sound';
import {
  ACHIEVEMENTS,
  loadCustomQuotes,
  loadLeaderboard,
  loadUnlockedAchievements,
  recordLeaderboardEntry,
  saveCustomQuotes,
  saveDailyCompletion,
  unlockAchievements,
} from './utils/storage';

const DEFAULT_CONFIG: MatchConfig = {
  mode: 'solo',
  categoryFilter: 'All',
  difficulty: 'Easy',
  scoringMode: 'standard',
  targetScore: 100,
  player1Name: 'Captain',
  player2Name: 'Challenger',
  maxRounds: 0,
};

function createPlayers(config: MatchConfig): PlayerState[] {
  const p1: PlayerState = {
    id: 1,
    name: config.player1Name.trim() || 'Captain',
    score: 0,
    correctCount: 0,
    partialCount: 0,
    streak: 0,
    bestStreak: 0,
  };
  if (config.mode !== 'duel') return [p1];
  const p2: PlayerState = {
    id: 2,
    name: config.player2Name.trim() || 'Challenger',
    score: 0,
    correctCount: 0,
    partialCount: 0,
    streak: 0,
    bestStreak: 0,
  };
  return [p1, p2];
}

export default function App() {
  const [screen, setScreen] = useState<GameScreen>('TITLE_MENU');
  const [config, setConfig] = useState<MatchConfig>(DEFAULT_CONFIG);
  const [customQuotes, setCustomQuotes] = useState<QuoteItem[]>(() => loadCustomQuotes());
  const [leaderboard, setLeaderboard] = useState<LeaderboardEntry[]>(() => loadLeaderboard());
  const [unlockedAchievements, setUnlockedAchievements] = useState<string[]>(() => loadUnlockedAchievements());
  const [newlyUnlockedIds, setNewlyUnlockedIds] = useState<string[]>([]);

  const [muted, setMuted] = useState(false);
  const [activeModal, setActiveModal] = useState<'none' | 'leaderboard' | 'studio' | 'achievements'>('none');

  // Active match state
  const [deck, setDeck] = useState<QuoteItem[]>([]);
  const [deckIndex, setDeckIndex] = useState(0);
  const [roundNumber, setRoundNumber] = useState(1);
  const [players, setPlayers] = useState<PlayerState[]>(() => createPlayers(DEFAULT_CONFIG));
  const [history, setHistory] = useState<RoundRecord[]>([]);

  const allQuotes = useMemo(() => [...customQuotes, ...BUILTIN_QUOTES], [customQuotes]);

  const handleToggleMute = useCallback(() => {
    setMuted((prev) => {
      const next = !prev;
      soundEngine.setMuted(next);
      return next;
    });
  }, []);

  const startGame = useCallback(
    (overrideMode?: GameMode) => {
      const effectiveMode = overrideMode ?? config.mode;
      const effectiveConfig: MatchConfig = {
        ...config,
        mode: effectiveMode,
        maxRounds: effectiveMode === 'daily' ? 25 : 0,
      };
      if (overrideMode) {
        setConfig(effectiveConfig);
      }

      const nextDeck =
        effectiveMode === 'daily'
          ? getDailyDeck(allQuotes, 25)
          : buildPlayableDeck(allQuotes, effectiveConfig.categoryFilter, effectiveConfig.difficulty);

      setDeck(nextDeck);
      setDeckIndex(0);
      setRoundNumber(1);
      setPlayers(createPlayers(effectiveConfig));
      setHistory([]);
      setNewlyUnlockedIds([]);
      setActiveModal('none');
      setScreen('PLAYING');
      soundEngine.playCurtainOpen();
    },
    [config, allQuotes]
  );

  const finalizeMatch = useCallback(
    (finalPlayers: PlayerState[], finalHistory: RoundRecord[]) => {
      soundEngine.playVictory();
      const sorted = [...finalPlayers].sort((a, b) => b.score - a.score);
      const topPlayer = sorted[0];

      const fullMatches = finalHistory.filter((r) => r.outcome === 'full').length;
      const accuracy = finalHistory.length > 0 ? Math.round((fullMatches / finalHistory.length) * 100) : 0;

      // Record Top 10 entry
      const updatedBoard = recordLeaderboardEntry({
        id: `lb-${Date.now()}`,
        playerName: topPlayer.name,
        mode: config.mode,
        difficulty: config.difficulty,
        score: topPlayer.score,
        targetScore: config.targetScore,
        correctLines: fullMatches,
        totalLines: finalHistory.length,
        accuracy,
        dateIso: new Date().toISOString(),
      });
      setLeaderboard(updatedBoard);

      if (config.mode === 'daily') {
        saveDailyCompletion(getTodayKey(), topPlayer.score, accuracy);
      }

      // Evaluate achievements
      const toUnlock: string[] = ['first-spotlight'];
      if (topPlayer.score >= 100) toUnlock.push('century-club');
      if (topPlayer.score >= 500) toUnlock.push('grand-marquee');
      if (finalPlayers.some((p) => p.bestStreak >= 5)) toUnlock.push('hot-streak');

      const movieHits = finalHistory.filter((r) => r.outcome === 'full' && r.quote.subCategory === 'Movies').length;
      const sitcomHits = finalHistory.filter((r) => r.outcome === 'full' && r.quote.subCategory === 'Sitcoms').length;
      const daytimeHits = finalHistory.filter(
        (r) => r.outcome === 'full' && r.quote.subCategory === 'Daytime TV'
      ).length;
      const cartoonHits = finalHistory.filter((r) => r.outcome === 'full' && r.quote.subCategory === 'Cartoons').length;

      if (movieHits >= 5) toUnlock.push('cinema-buff');
      if (sitcomHits >= 5) toUnlock.push('sitcom-scholar');
      if (daytimeHits >= 3) toUnlock.push('daytime-detective');
      if (cartoonHits >= 5) toUnlock.push('cartoon-connoisseur');

      const beforeSet = new Set(unlockedAchievements);
      const fresh = toUnlock.filter((id) => !beforeSet.has(id));
      const allUnlocked = unlockAchievements(toUnlock);
      setUnlockedAchievements(allUnlocked);
      setNewlyUnlockedIds(fresh);

      setScreen('GAME_OVER');
    },
    [config, unlockedAchievements]
  );

  const handleCommitRound = useCallback(
    (record: RoundRecord) => {
      setHistory((prev) => [...prev, record]);
      setPlayers((prevPlayers) =>
        prevPlayers.map((p) => {
          if (record.answeredBy !== p.id) {
            return p;
          }
          const nextScore = Math.max(0, p.score + record.pointsAwarded);
          const isFull = record.outcome === 'full';
          const nextStreak = isFull ? p.streak + 1 : 0;
          return {
            ...p,
            score: nextScore,
            correctCount: p.correctCount + (isFull ? 1 : 0),
            partialCount: p.partialCount + (record.outcome === 'partial' ? 1 : 0),
            streak: nextStreak,
            bestStreak: Math.max(p.bestStreak, nextStreak),
          };
        })
      );
    },
    []
  );

  const handleAdvanceRound = useCallback(() => {
    const someoneWon = config.mode !== 'daily' && players.some((p) => p.score >= config.targetScore);
    const dailyEnded = config.mode === 'daily' && roundNumber >= deck.length;

    if (someoneWon || dailyEnded) {
      finalizeMatch(players, history);
      return;
    }

    const nextIdx = deckIndex + 1;
    if (nextIdx >= deck.length) {
      // Marathon mode reached end of current deck — reshuffle so 500-pt runs never stall
      const freshDeck = buildPlayableDeck(allQuotes, config.categoryFilter, config.difficulty);
      setDeck(freshDeck);
      setDeckIndex(0);
    } else {
      setDeckIndex(nextIdx);
    }
    setRoundNumber((r) => r + 1);
  }, [config, players, roundNumber, deck.length, deckIndex, finalizeMatch, history, allQuotes]);

  // Global keyboard shortcuts (Esc pause/close modal, M mute, Enter on Title Screen)
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement | null;
      const inInput =
        target?.tagName === 'INPUT' || target?.tagName === 'TEXTAREA' || target?.tagName === 'SELECT';

      if (e.key === 'Escape') {
        if (activeModal !== 'none') {
          setActiveModal('none');
        } else if (screen === 'PLAYING') {
          setScreen('PAUSED');
        } else if (screen === 'PAUSED') {
          setScreen('PLAYING');
        }
        return;
      }

      if (!inInput && e.key.toLowerCase() === 'm') {
        handleToggleMute();
        return;
      }

      if (!inInput && activeModal === 'none' && screen === 'TITLE_MENU' && e.key === 'Enter') {
        e.preventDefault();
        startGame();
      }
    };

    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [activeModal, screen, handleToggleMute, startGame]);

  const handleAddCustomQuote = (q: QuoteItem) => {
    const updated = [q, ...customQuotes];
    setCustomQuotes(updated);
    saveCustomQuotes(updated);
  };

  const handleDeleteCustomQuote = (id: string) => {
    const updated = customQuotes.filter((q) => q.id !== id);
    setCustomQuotes(updated);
    saveCustomQuotes(updated);
  };

  const handleImportQuotes = (imported: QuoteItem[]) => {
    const normalized = imported.map((q, i) => ({
      ...q,
      id: q.id || `custom-import-${Date.now()}-${i}`,
      isCustom: true,
    }));
    const updated = [...normalized, ...customQuotes];
    setCustomQuotes(updated);
    saveCustomQuotes(updated);
  };

  const currentQuote = deck[deckIndex];

  return (
    <div className="relative min-h-screen w-full overflow-x-hidden bg-[#0A090D] text-[#F5F2EB]">
      <MarqueeBackdrop />

      {screen === 'TITLE_MENU' && (
        <TitleScreen
          config={config}
          allQuotes={allQuotes}
          customCount={customQuotes.length}
          unlockedCount={unlockedAchievements.length}
          totalAchievements={ACHIEVEMENTS.length}
          muted={muted}
          onToggleMute={handleToggleMute}
          onChangeConfig={(patch) => setConfig((prev) => ({ ...prev, ...patch }))}
          onStartGame={startGame}
          onOpenLeaderboard={() => setActiveModal('leaderboard')}
          onOpenStudio={() => setActiveModal('studio')}
          onOpenAchievements={() => setActiveModal('achievements')}
        />
      )}

      {(screen === 'PLAYING' || screen === 'PAUSED' || screen === 'GAME_OVER') && currentQuote && (
        <GamePlayView
          config={config}
          players={players}
          currentQuote={currentQuote}
          roundNumber={roundNumber}
          totalRoundsInDeck={deck.length}
          paused={screen !== 'PLAYING'}
          muted={muted}
          onToggleMute={handleToggleMute}
          onPause={() => setScreen('PAUSED')}
          onCommitRound={handleCommitRound}
          onAdvanceRound={handleAdvanceRound}
        />
      )}

      {screen === 'PAUSED' && (
        <PauseModal
          onResume={() => setScreen('PLAYING')}
          onRestart={() => startGame()}
          onExitToTitle={() => setScreen('TITLE_MENU')}
        />
      )}

      {screen === 'GAME_OVER' && (
        <EndModal
          config={config}
          players={players}
          history={history}
          newlyUnlockedIds={newlyUnlockedIds}
          onPlayAgain={() => startGame()}
          onExitToTitle={() => setScreen('TITLE_MENU')}
        />
      )}

      {activeModal === 'leaderboard' && (
        <LeaderboardModal entries={leaderboard} onClose={() => setActiveModal('none')} />
      )}

      {activeModal === 'studio' && (
        <QuoteStudioModal
          customQuotes={customQuotes}
          onAddQuote={handleAddCustomQuote}
          onDeleteQuote={handleDeleteCustomQuote}
          onImportQuotes={handleImportQuotes}
          onClose={() => setActiveModal('none')}
        />
      )}

      {activeModal === 'achievements' && (
        <AchievementsModal unlockedIds={unlockedAchievements} onClose={() => setActiveModal('none')} />
      )}
    </div>
  );
}

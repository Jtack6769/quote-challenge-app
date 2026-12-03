import React, { useEffect, useRef, useState } from 'react';
import { Pause, Volume2, VolumeX, Lightbulb, SkipForward, ArrowRight, Check, X } from 'lucide-react';
import { MatchConfig, PlayerState, QuoteItem, RoundRecord } from '../types/game';
import { evaluateQuoteGuess, getInitialsHint } from '../utils/matching';
import { soundEngine } from '../utils/sound';

interface GamePlayViewProps {
  config: MatchConfig;
  players: PlayerState[];
  currentQuote: QuoteItem;
  roundNumber: number;
  totalRoundsInDeck: number;
  paused: boolean;
  muted: boolean;
  onToggleMute: () => void;
  onPause: () => void;
  onCommitRound: (record: RoundRecord) => void;
  onAdvanceRound: () => void;
}

const ROUND_DURATION = 60;

export const GamePlayView: React.FC<GamePlayViewProps> = ({
  config,
  players,
  currentQuote,
  roundNumber,
  totalRoundsInDeck,
  paused,
  muted,
  onToggleMute,
  onPause,
  onCommitRound,
  onAdvanceRound,
}) => {
  const isDuel = config.mode === 'duel';

  const [timeLeft, setTimeLeft] = useState<number>(ROUND_DURATION);
  const [buzzedPlayer, setBuzzedPlayer] = useState<1 | 2 | null>(isDuel ? null : 1);
  const [lockedOutPlayer, setLockedOutPlayer] = useState<1 | 2 | null>(null);
  const [stealNotice, setStealNotice] = useState<string>('');

  const [guessedShow, setGuessedShow] = useState('');
  const [guessedCharacter, setGuessedCharacter] = useState('');
  const [guessedContext, setGuessedContext] = useState('');
  const [hintTier, setHintTier] = useState<0 | 1 | 2>(0);
  const [roundResult, setRoundResult] = useState<RoundRecord | null>(null);

  const showInputRef = useRef<HTMLInputElement | null>(null);

  // Reset local round state whenever quote or roundNumber changes
  useEffect(() => {
    setTimeLeft(ROUND_DURATION);
    setBuzzedPlayer(isDuel ? null : 1);
    setLockedOutPlayer(null);
    setStealNotice('');
    setGuessedShow('');
    setGuessedCharacter('');
    setGuessedContext('');
    setHintTier(0);
    setRoundResult(null);

    if (!isDuel) {
      setTimeout(() => showInputRef.current?.focus(), 60);
    }
  }, [currentQuote.id, roundNumber, isDuel]);

  // Focus input when someone buzzes in during duel
  useEffect(() => {
    if (isDuel && buzzedPlayer !== null && !roundResult) {
      setTimeout(() => showInputRef.current?.focus(), 40);
    }
  }, [isDuel, buzzedPlayer, roundResult]);

  // 60-second countdown loop
  useEffect(() => {
    if (paused || roundResult !== null) return;

    const timer = window.setInterval(() => {
      setTimeLeft((prev) => {
        if (prev <= 1) {
          window.clearInterval(timer);
          return 0;
        }
        if (prev <= 11) {
          soundEngine.playTick(prev <= 6);
        }
        return prev - 1;
      });
    }, 1000);

    return () => window.clearInterval(timer);
  }, [paused, roundResult]);

  // Handle clock expiration
  useEffect(() => {
    if (timeLeft === 0 && roundResult === null && !paused) {
      soundEngine.playWrong();
      const timeoutRecord: RoundRecord = {
        roundNumber,
        quote: currentQuote,
        answeredBy: buzzedPlayer,
        guessedShow,
        guessedCharacter,
        showCorrect: false,
        characterCorrect: false,
        bonusEarned: false,
        pointsAwarded: 0,
        outcome: 'timeout',
        timeRemaining: 0,
      };
      setRoundResult(timeoutRecord);
      onCommitRound(timeoutRecord);
    }
  }, [timeLeft, roundResult, paused, roundNumber, currentQuote, buzzedPlayer, guessedShow, guessedCharacter, onCommitRound]);

  // Duel keyboard buzzers (A = Player 1, L = Player 2) and Enter to advance after reveal
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (paused) return;

      const target = e.target as HTMLElement | null;
      if (roundResult !== null) {
        if (target?.tagName === 'BUTTON') return;
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          onAdvanceRound();
        }
        return;
      }

      if (isDuel && buzzedPlayer === null) {
        const key = e.key.toLowerCase();
        if (key === 'a' && lockedOutPlayer !== 1) {
          e.preventDefault();
          handleBuzz(1);
        } else if (key === 'l' && lockedOutPlayer !== 2) {
          e.preventDefault();
          handleBuzz(2);
        }
      }
    };

    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  });

  const handleBuzz = (playerId: 1 | 2) => {
    if (!isDuel || buzzedPlayer !== null || lockedOutPlayer === playerId || roundResult !== null) return;
    soundEngine.playBuzzer(playerId);
    setBuzzedPlayer(playerId);
    setStealNotice('');
  };

  const handleSubmitGuess = (e: React.FormEvent) => {
    e.preventDefault();
    if (roundResult !== null || buzzedPlayer === null) return;
    if (!guessedShow.trim() && !guessedCharacter.trim()) return;

    const evalRes = evaluateQuoteGuess(
      currentQuote,
      guessedShow,
      guessedCharacter,
      config.difficulty,
      guessedContext
    );

    const bothCorrect = evalRes.showCorrect && evalRes.characterCorrect;
    const eitherCorrect = evalRes.showCorrect || evalRes.characterCorrect;

    // In Duel mode, if the first player doesn't get BOTH right (or any points in Classic) and the other player hasn't tried yet, allow a Steal!
    if (isDuel && !bothCorrect && lockedOutPlayer === null && timeLeft > 2) {
      if (config.scoringMode === 'standard' || !eitherCorrect) {
        soundEngine.playWrong();
        const otherPlayer: 1 | 2 = buzzedPlayer === 1 ? 2 : 1;
        const otherName = players.find((p) => p.id === otherPlayer)?.name ?? `Player ${otherPlayer}`;
        const missedName = players.find((p) => p.id === buzzedPlayer)?.name ?? `Player ${buzzedPlayer}`;
        setLockedOutPlayer(buzzedPlayer);
        setBuzzedPlayer(null);
        setGuessedShow('');
        setGuessedCharacter('');
        setGuessedContext('');
        setStealNotice(`${missedName} missed — ${otherName} can buzz in to steal!`);
        return;
      }
    }

    let points = 0;
    let outcome: RoundRecord['outcome'] = 'missed';

    if (bothCorrect) {
      points = 10 + (evalRes.bonusEarned ? 1 : 0);
      outcome = 'full';
      soundEngine.playCorrect();
    } else if (config.scoringMode === 'classic' && eitherCorrect) {
      points = 5 + (evalRes.bonusEarned ? 1 : 0);
      outcome = 'partial';
      soundEngine.playPartial();
    } else {
      soundEngine.playWrong();
    }

    const record: RoundRecord = {
      roundNumber,
      quote: currentQuote,
      answeredBy: buzzedPlayer,
      guessedShow,
      guessedCharacter,
      showCorrect: evalRes.showCorrect,
      characterCorrect: evalRes.characterCorrect,
      bonusEarned: evalRes.bonusEarned,
      pointsAwarded: points,
      outcome,
      timeRemaining: timeLeft,
    };

    setRoundResult(record);
    onCommitRound(record);
  };

  const handleSkip = () => {
    if (roundResult !== null) return;
    soundEngine.playWrong();
    const record: RoundRecord = {
      roundNumber,
      quote: currentQuote,
      answeredBy: isDuel ? buzzedPlayer : 1,
      guessedShow: '',
      guessedCharacter: '',
      showCorrect: false,
      characterCorrect: false,
      bonusEarned: false,
      pointsAwarded: isDuel ? 0 : -1,
      outcome: 'skipped',
      timeRemaining: timeLeft,
    };
    setRoundResult(record);
    onCommitRound(record);
  };

  const progressPct = Math.max(0, Math.min(100, (timeLeft / ROUND_DURATION) * 100));
  const timerUrgent = timeLeft <= 10;

  return (
    <div className="relative z-10 flex min-h-screen w-full flex-col justify-between px-4 py-5 md:px-10 md:py-7">
      {/* Unobtrusive Top Perimeter HUD */}
      <header className="mx-auto flex w-full max-w-5xl flex-wrap items-center justify-between gap-4">
        {/* Score Cluster */}
        <div className="flex items-center gap-4">
          {players.map((p) => {
            const pct = Math.min(100, Math.round((p.score / config.targetScore) * 100));
            const isActive = buzzedPlayer === p.id && roundResult === null;
            return (
              <div
                key={p.id}
                className={`min-w-[148px] rounded-xl border px-4 py-2.5 transition-colors ${
                  isActive
                    ? 'border-rose-500 bg-[#1D1318]'
                    : 'border-[#D4A843]/25 bg-[#141218]/90'
                }`}
              >
                <div className="flex items-center justify-between gap-3 text-xs">
                  <span className="truncate font-medium text-[#EDE7DA]">{p.name}</span>
                  <span className="font-mono-nums font-bold text-[#F5D77F]">
                    {p.score}
                    {config.mode !== 'daily' ? `/${config.targetScore}` : ''}
                  </span>
                </div>
                {config.mode !== 'daily' && (
                  <div className="mt-1.5 h-1.5 w-full overflow-hidden rounded-full bg-[#24202B]">
                    <div
                      className={`h-full transition-transform duration-300 origin-left ${
                        p.id === 1 ? 'bg-rose-500' : 'bg-[#E5B84B]'
                      }`}
                      style={{ transform: `scaleX(${pct / 100})` }}
                    />
                  </div>
                )}
              </div>
            );
          })}
        </div>

        {/* Round Info + 60s Clock + Controls */}
        <div className="flex items-center gap-3">
          <div className="hidden text-right text-xs text-[#A79E8D] sm:block">
            <div className="tabular-nums">
              {config.mode === 'daily'
                ? `Line ${roundNumber} of ${totalRoundsInDeck}`
                : `Line ${roundNumber} · ${config.difficulty}`}
            </div>
            <div>{config.categoryFilter}</div>
          </div>

          {/* 60-Second Clock */}
          <div
            className={`flex h-11 min-w-[84px] items-center justify-center rounded-xl border px-3.5 font-mono-nums text-lg font-bold ${
              timerUrgent && roundResult === null
                ? 'border-rose-500 bg-rose-950/50 text-rose-300'
                : 'border-[#D4A843]/35 bg-[#141218] text-[#F5D77F]'
            }`}
            aria-live="polite"
            aria-label={`${timeLeft} seconds remaining`}
          >
            0:{String(timeLeft).padStart(2, '0')}
          </div>

          <button
            type="button"
            onClick={onToggleMute}
            aria-label={muted ? 'Unmute audio' : 'Mute audio'}
            className="inline-flex h-11 w-11 items-center justify-center rounded-xl border border-[#D4A843]/25 bg-[#141218] text-[#EDE7DA] hover:border-[#D4A843]/60"
          >
            {muted ? <VolumeX className="h-4 w-4 text-rose-400" /> : <Volume2 className="h-4 w-4 text-[#E5B84B]" />}
          </button>

          <button
            type="button"
            onClick={onPause}
            aria-label="Pause game"
            className="inline-flex h-11 w-11 items-center justify-center rounded-xl border border-[#D4A843]/25 bg-[#141218] text-[#EDE7DA] hover:border-[#D4A843]/60"
          >
            <Pause className="h-4 w-4" />
          </button>
        </div>
      </header>

      {/* Center Stage Spotlight */}
      <main className="mx-auto my-auto w-full max-w-3xl py-6">
        <div className="rounded-2xl border border-[#D4A843]/35 bg-[#141218]/95 p-6 shadow-2xl md:p-9">
          {/* Countdown progress bar */}
          <div className="mb-6 h-1 w-full overflow-hidden rounded-full bg-[#24202B]">
            <div
              className={`h-full origin-left transition-transform duration-500 ${
                timerUrgent ? 'bg-rose-500' : 'bg-[#E5B84B]'
              }`}
              style={{ transform: `scaleX(${progressPct / 100})` }}
            />
          </div>

          {/* Unboxed Metadata Line (Zero pills!) */}
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-[#B8B0A0]">
            <span>
              {currentQuote.category} · {currentQuote.subCategory}
            </span>
            <span>
              {hintTier >= 1 ? `Released ${currentQuote.year}` : `Worth 10 points`}
              {currentQuote.isCustom ? ' · Custom Deck' : ''}
            </span>
          </div>

          {/* The Spoken Quote */}
          <blockquote className="mt-5 text-center font-display text-2xl leading-snug font-semibold text-[#F5F2EB] md:text-4xl">
            &ldquo;{currentQuote.quote}&rdquo;
          </blockquote>

          {/* Multi-tier Hint Display */}
          {hintTier === 2 && roundResult === null && (
            <div className="mt-5 flex flex-wrap items-center justify-center gap-6 border-y border-[#D4A843]/15 py-3 text-xs text-[#E5B84B]">
              <span>Title hint: {getInitialsHint(currentQuote.show)}</span>
              <span>Character hint: {getInitialsHint(currentQuote.character)}</span>
            </div>
          )}

          {/* TWO-PLAYER BUZZER STAGE */}
          {isDuel && buzzedPlayer === null && roundResult === null && (
            <div className="mt-8 space-y-4">
              {stealNotice && (
                <p className="text-center text-sm font-medium text-[#E5B84B]">{stealNotice}</p>
              )}
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                {players.map((p) => {
                  const locked = lockedOutPlayer === p.id;
                  return (
                    <button
                      key={p.id}
                      type="button"
                      disabled={locked}
                      onClick={() => handleBuzz(p.id)}
                      className={`flex h-20 flex-col items-center justify-center rounded-xl border px-5 transition-all duration-150 ${
                        locked
                          ? 'border-[#D4A843]/10 bg-[#0E0C12] text-[#6E675C] opacity-50'
                          : p.id === 1
                            ? 'border-rose-500/70 bg-rose-950/35 text-white hover:bg-rose-900/50 active:scale-[0.98]'
                            : 'border-[#E5B84B]/70 bg-[#251E10] text-[#F5D77F] hover:bg-[#312815] active:scale-[0.98]'
                      }`}
                    >
                      <span className="text-base font-semibold">
                        {locked ? `${p.name} · Locked Out` : `${p.name} — I Have It!`}
                      </span>
                      <span className="mt-0.5 text-xs opacity-80">
                        {locked ? 'Awaiting steal' : `Press ${p.id === 1 ? 'A' : 'L'} or Click`}
                      </span>
                    </button>
                  );
                })}
              </div>
              <div className="flex justify-center pt-1">
                <button
                  type="button"
                  onClick={handleSkip}
                  className="inline-flex h-10 items-center gap-1.5 rounded-lg px-4 text-xs font-medium text-[#A79E8D] hover:bg-[#1E1B24] hover:text-[#F5F2EB]"
                >
                  <SkipForward className="h-3.5 w-3.5" />
                  <span>Nobody knows · Reveal answer</span>
                </button>
              </div>
            </div>
          )}

          {/* ANSWER INPUT FORM (Solo OR Buzzed Duelist) */}
          {buzzedPlayer !== null && roundResult === null && (
            <form onSubmit={handleSubmitGuess} className="mt-8 space-y-4">
              {isDuel && (
                <div className="text-center text-xs font-semibold tracking-wider text-rose-300">
                  {players.find((p) => p.id === buzzedPlayer)?.name} has the floor
                </div>
              )}

              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div>
                  <label htmlFor="guess-show" className="mb-1.5 block text-xs font-medium text-rose-300">
                    Movie or TV Show
                  </label>
                  <input
                    id="guess-show"
                    ref={showInputRef}
                    type="text"
                    autoComplete="off"
                    value={guessedShow}
                    onChange={(e) => setGuessedShow(e.target.value)}
                    placeholder="Name the movie or show..."
                    className="h-12 w-full rounded-xl border border-[#D4A843]/30 bg-[#0B0A0E] px-4 text-sm text-[#F5F2EB] placeholder-[#6E675C] focus:border-[#E5B84B] focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="guess-character" className="mb-1.5 block text-xs font-medium text-[#E5B84B]">
                    Character Who Said It
                  </label>
                  <input
                    id="guess-character"
                    type="text"
                    autoComplete="off"
                    value={guessedCharacter}
                    onChange={(e) => setGuessedCharacter(e.target.value)}
                    placeholder="Name the character..."
                    className="h-12 w-full rounded-xl border border-[#D4A843]/30 bg-[#0B0A0E] px-4 text-sm text-[#F5F2EB] placeholder-[#6E675C] focus:border-[#E5B84B] focus:outline-none"
                  />
                </div>
              </div>

              {currentQuote.contextLine && (
                <div>
                  <label htmlFor="guess-context" className="mb-1.5 block text-xs text-[#A79E8D]">
                    Line before or after (optional +1 bonus point)
                  </label>
                  <input
                    id="guess-context"
                    type="text"
                    autoComplete="off"
                    value={guessedContext}
                    onChange={(e) => setGuessedContext(e.target.value)}
                    placeholder="Supply a surrounding line for +1 bonus..."
                    className="h-11 w-full rounded-xl border border-[#D4A843]/20 bg-[#0B0A0E] px-4 text-sm text-[#F5F2EB] placeholder-[#6E675C] focus:border-[#E5B84B] focus:outline-none"
                  />
                </div>
              )}

              <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    disabled={hintTier >= 2}
                    onClick={() => setHintTier((t) => (t === 0 ? 1 : 2))}
                    className="inline-flex h-11 items-center gap-1.5 rounded-xl border border-[#D4A843]/25 bg-[#1B1821] px-4 text-xs font-medium text-[#E5B84B] hover:border-[#D4A843]/55 disabled:opacity-40"
                  >
                    <Lightbulb className="h-3.5 w-3.5" />
                    <span>{hintTier === 0 ? 'Hint: Year' : hintTier === 1 ? 'Hint: Initials' : 'Hints Shown'}</span>
                  </button>
                  <button
                    type="button"
                    onClick={handleSkip}
                    className="inline-flex h-11 items-center gap-1.5 rounded-xl border border-[#D4A843]/20 bg-transparent px-4 text-xs font-medium text-[#A79E8D] hover:bg-[#1B1821] hover:text-[#F5F2EB]"
                  >
                    <SkipForward className="h-3.5 w-3.5" />
                    <span>{isDuel ? 'Pass' : 'Skip (-1 pt)'}</span>
                  </button>
                </div>

                <button
                  type="submit"
                  className="inline-flex h-11 items-center justify-center rounded-xl bg-rose-600 px-7 text-sm font-semibold text-white transition-colors hover:bg-rose-500"
                >
                  Lock In Answer
                </button>
              </div>
            </form>
          )}

          {/* ROUND REVEAL STATE */}
          {roundResult !== null && (
            <div className="mt-8 rounded-xl border border-[#D4A843]/30 bg-[#0E0C12] p-5">
              <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#D4A843]/15 pb-3">
                <div className="text-sm font-semibold text-[#F5F2EB]">
                  {roundResult.outcome === 'full' && 'Spotlight Match!'}
                  {roundResult.outcome === 'partial' && 'Partial Match (Classic Scoring)'}
                  {roundResult.outcome === 'missed' && 'Not Quite'}
                  {roundResult.outcome === 'skipped' && 'Line Skipped'}
                  {roundResult.outcome === 'timeout' && 'Time Up — 60 Seconds Elapsed'}
                </div>
                <div className="font-mono-nums text-base font-bold">
                  {roundResult.pointsAwarded > 0 ? (
                    <span className="text-emerald-400">+{roundResult.pointsAwarded} points</span>
                  ) : roundResult.pointsAwarded < 0 ? (
                    <span className="text-rose-400">{roundResult.pointsAwarded} point</span>
                  ) : (
                    <span className="text-[#A79E8D]">0 points</span>
                  )}
                </div>
              </div>

              <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2">
                <div className="flex items-start gap-2.5">
                  {roundResult.showCorrect ? (
                    <Check className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400" />
                  ) : (
                    <X className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
                  )}
                  <div>
                    <div className="text-xs text-[#A79E8D]">Movie or Show</div>
                    <div className="text-base font-semibold text-[#F5F2EB]">
                      {currentQuote.show} ({currentQuote.year})
                    </div>
                  </div>
                </div>

                <div className="flex items-start gap-2.5">
                  {roundResult.characterCorrect ? (
                    <Check className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400" />
                  ) : (
                    <X className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
                  )}
                  <div>
                    <div className="text-xs text-[#A79E8D]">Character</div>
                    <div className="text-base font-semibold text-[#F5F2EB]">{currentQuote.character}</div>
                  </div>
                </div>
              </div>

              {currentQuote.contextLine && (
                <p className="mt-3 text-xs text-[#B8B0A0]">
                  Companion line: &ldquo;{currentQuote.contextLine}&rdquo;
                  {roundResult.bonusEarned ? ' (+1 bonus awarded)' : ''}
                </p>
              )}

              <div className="mt-5 flex justify-end">
                <button
                  type="button"
                  onClick={onAdvanceRound}
                  className="inline-flex h-11 items-center gap-2 rounded-xl bg-rose-600 px-6 text-sm font-semibold text-white transition-colors hover:bg-rose-500"
                >
                  <span>Next Line</span>
                  <ArrowRight className="h-4 w-4" />
                </button>
              </div>
            </div>
          )}
        </div>
      </main>

      {/* Bottom quiet control hint */}
      <footer className="mx-auto flex w-full max-w-5xl items-center justify-center text-xs text-[#8D8576]">
        <span>
          {isDuel
            ? 'A Player 1 Buzz · L Player 2 Buzz · Enter Submit / Next · Esc Pause · M Mute'
            : 'Enter Submit / Next · Esc Pause · M Mute'}
        </span>
      </footer>
    </div>
  );
};

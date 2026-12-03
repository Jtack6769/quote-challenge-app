import React from 'react';
import { Award, CheckCircle2, RotateCcw, Home, Play } from 'lucide-react';
import { MatchConfig, PlayerState, RoundRecord } from '../types/game';
import { ACHIEVEMENTS } from '../utils/storage';

interface PauseModalProps {
  onResume: () => void;
  onRestart: () => void;
  onExitToTitle: () => void;
}

export const PauseModal: React.FC<PauseModalProps> = ({ onResume, onRestart, onExitToTitle }) => {
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/85 p-4"
      role="dialog"
      aria-modal="true"
      aria-label="Game Paused"
    >
      <div className="w-full max-w-md rounded-2xl border border-[#D4A843]/35 bg-[#141218] p-7 text-center shadow-2xl">
        <div className="text-xs font-semibold tracking-widest text-[#E5B84B]">INTERMISSION</div>
        <h2 className="mt-2 font-display text-3xl font-semibold text-[#F5F2EB]">Show Paused</h2>
        <p className="mt-2 text-sm text-[#A79E8D]">The 60-second spotlight clock is holding while you catch your breath.</p>

        <div className="mt-6 flex flex-col gap-3">
          <button
            type="button"
            onClick={onResume}
            className="inline-flex h-11 items-center justify-center gap-2 rounded-xl bg-rose-600 px-5 text-sm font-semibold text-white transition-colors hover:bg-rose-500 whitespace-nowrap"
          >
            <Play className="h-4 w-4" />
            <span>Resume Show</span>
          </button>
          <button
            type="button"
            onClick={onRestart}
            className="inline-flex h-11 items-center justify-center gap-2 rounded-xl border border-[#D4A843]/30 bg-[#1C1922] px-5 text-sm font-medium text-[#F5F2EB] transition-colors hover:border-[#D4A843]/60 whitespace-nowrap"
          >
            <RotateCcw className="h-4 w-4 text-[#E5B84B]" />
            <span>Restart Match</span>
          </button>
          <button
            type="button"
            onClick={onExitToTitle}
            className="inline-flex h-11 items-center justify-center gap-2 rounded-xl border border-[#D4A843]/20 bg-transparent px-5 text-sm font-medium text-[#B8B0A0] transition-colors hover:bg-[#1C1922] hover:text-[#F5F2EB] whitespace-nowrap"
          >
            <Home className="h-4 w-4" />
            <span>Theater Entrance</span>
          </button>
        </div>
      </div>
    </div>
  );
};

interface EndModalProps {
  config: MatchConfig;
  players: PlayerState[];
  history: RoundRecord[];
  newlyUnlockedIds: string[];
  onPlayAgain: () => void;
  onExitToTitle: () => void;
}

export const EndModal: React.FC<EndModalProps> = ({
  config,
  players,
  history,
  newlyUnlockedIds,
  onPlayAgain,
  onExitToTitle,
}) => {
  const isDuel = config.mode === 'duel';
  const sorted = [...players].sort((a, b) => b.score - a.score);
  const winner = sorted[0];
  const isTie = isDuel && sorted.length > 1 && sorted[0].score === sorted[1].score;

  const totalFull = history.filter((r) => r.outcome === 'full').length;
  const accuracy = history.length > 0 ? Math.round((totalFull / history.length) * 100) : 0;

  const unlockedObjects = ACHIEVEMENTS.filter((a) => newlyUnlockedIds.includes(a.id));

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/85 p-4"
      role="dialog"
      aria-modal="true"
      aria-label="Match Results"
    >
      <div className="w-full max-w-3xl rounded-2xl border border-[#D4A843]/40 bg-[#141218] p-6 md:p-8 shadow-2xl">
        <div className="border-b border-[#D4A843]/15 pb-5 text-center">
          <div className="text-xs font-semibold tracking-widest text-[#E5B84B]">
            {config.mode === 'daily' ? 'DAILY MATINEE COMPLETE' : 'FINAL CURTAIN CALL'}
          </div>
          <h2 className="mt-2 font-display text-3xl font-bold text-[#F5F2EB] md:text-4xl">
            {isDuel
              ? isTie
                ? 'Dead Heat at the Marquee'
                : `${winner.name} Wins the Spotlight!`
              : winner.score >= config.targetScore
                ? `${winner.name} Reached ${config.targetScore} Points!`
                : `Final Score: ${winner.score} Points`}
          </h2>
          <p className="mt-1.5 text-sm text-[#A79E8D]">
            {config.categoryFilter} · {config.difficulty} · {history.length} quotes played · {accuracy}% full-match
            accuracy
          </p>
        </div>

        {/* Score Summary Row */}
        <div className={`mt-5 grid gap-3 ${isDuel ? 'grid-cols-2' : 'grid-cols-3'}`}>
          {players.map((p) => (
            <div
              key={p.id}
              className={`rounded-xl border p-4 ${
                p.id === winner.id && !isTie
                  ? 'border-[#E5B84B]/60 bg-[#1D1812]'
                  : 'border-[#D4A843]/20 bg-[#0E0C12]'
              }`}
            >
              <div className="text-xs text-[#A79E8D]">{p.name}</div>
              <div className="mt-1 font-mono-nums text-3xl font-bold text-[#F5D77F]">{p.score} pts</div>
              <div className="mt-1 text-xs text-[#B8B0A0] tabular-nums">
                {p.correctCount} full · Best streak {p.bestStreak}
              </div>
            </div>
          ))}

          {!isDuel && (
            <>
              <div className="rounded-xl border border-[#D4A843]/20 bg-[#0E0C12] p-4">
                <div className="text-xs text-[#A79E8D]">Target Goal</div>
                <div className="mt-1 font-mono-nums text-3xl font-bold text-[#F5F2EB]">
                  {config.mode === 'daily' ? '25 lines' : `${config.targetScore} pts`}
                </div>
                <div className="mt-1 text-xs text-[#B8B0A0]">{config.scoringMode === 'standard' ? '10 pts / line' : '5 pts / answer'}</div>
              </div>
              <div className="rounded-xl border border-[#D4A843]/20 bg-[#0E0C12] p-4">
                <div className="text-xs text-[#A79E8D]">Accuracy</div>
                <div className="mt-1 font-mono-nums text-3xl font-bold text-rose-400">{accuracy}%</div>
                <div className="mt-1 text-xs text-[#B8B0A0] tabular-nums">
                  {totalFull} of {history.length} quotes
                </div>
              </div>
            </>
          )}
        </div>

        {/* Newly Unlocked Trophies */}
        {unlockedObjects.length > 0 && (
          <div className="mt-4 rounded-xl border border-[#E5B84B]/40 bg-[#1B1710] p-3.5">
            <div className="flex items-center gap-2 text-xs font-semibold text-[#E5B84B]">
              <Award className="h-4 w-4" />
              <span>New Trophy Wall Unlocks</span>
            </div>
            <div className="mt-2 flex flex-wrap gap-3">
              {unlockedObjects.map((a) => (
                <div key={a.id} className="flex items-center gap-1.5 text-xs text-[#F5F2EB]">
                  <CheckCircle2 className="h-3.5 w-3.5 text-emerald-400" />
                  <span>{a.title}</span>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Round Log */}
        <div className="mt-4 max-h-48 overflow-y-auto rounded-xl border border-[#D4A843]/15 bg-[#0B0A0E] p-3">
          <div className="mb-2 text-xs font-medium text-[#A79E8D]">Playbill Recap</div>
          <div className="divide-y divide-[#D4A843]/10">
            {history.map((item) => (
              <div key={`${item.roundNumber}-${item.quote.id}`} className="flex items-center justify-between gap-4 py-2 text-xs">
                <div className="min-w-0 flex-1">
                  <p className="truncate text-[#EDE7DA]">&ldquo;{item.quote.quote}&rdquo;</p>
                  <p className="mt-0.5 text-[#8D8576]">
                    {item.quote.show} · {item.quote.character}
                  </p>
                </div>
                <div className="shrink-0 font-mono-nums font-semibold">
                  {item.pointsAwarded > 0 ? (
                    <span className="text-emerald-400">+{item.pointsAwarded}</span>
                  ) : item.pointsAwarded < 0 ? (
                    <span className="text-rose-400">{item.pointsAwarded}</span>
                  ) : (
                    <span className="text-[#8D8576]">0</span>
                  )}
                </div>
              </div>
            ))}
          </div>
        </div>

        {/* Actions */}
        <div className="mt-6 flex flex-col gap-3 sm:flex-row">
          <button
            type="button"
            onClick={onPlayAgain}
            className="inline-flex h-12 flex-1 items-center justify-center gap-2 rounded-xl bg-rose-600 px-6 text-sm font-semibold text-white transition-colors hover:bg-rose-500 whitespace-nowrap"
          >
            <RotateCcw className="h-4 w-4" />
            <span>Play Again</span>
          </button>
          <button
            type="button"
            onClick={onExitToTitle}
            className="inline-flex h-12 flex-1 items-center justify-center gap-2 rounded-xl border border-[#D4A843]/30 bg-[#1C1922] px-6 text-sm font-medium text-[#F5F2EB] transition-colors hover:border-[#D4A843]/60 whitespace-nowrap"
          >
            <Home className="h-4 w-4 text-[#E5B84B]" />
            <span>Theater Entrance</span>
          </button>
        </div>
      </div>
    </div>
  );
};

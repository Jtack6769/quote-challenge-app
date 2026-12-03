import React, { useState } from 'react';
import { X, Trash2, Download, Upload, Check } from 'lucide-react';
import { Difficulty, LeaderboardEntry, QuoteItem, SubCategory } from '../types/game';
import { ACHIEVEMENTS } from '../utils/storage';

interface LeaderboardModalProps {
  entries: LeaderboardEntry[];
  onClose: () => void;
}

export const LeaderboardModal: React.FC<LeaderboardModalProps> = ({ entries, onClose }) => {
  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4"
      role="dialog"
      aria-modal="true"
      aria-label="Top 10 Leaderboard"
    >
      <div className="w-full max-w-2xl rounded-2xl border border-[#D4A843]/35 bg-[#141218] p-6 shadow-2xl">
        <div className="flex items-center justify-between border-b border-[#D4A843]/15 pb-4">
          <div>
            <h2 className="font-display text-2xl font-semibold text-[#F5F2EB]">Top 10 Marquee Scores</h2>
            <p className="mt-0.5 text-xs text-[#A79E8D]">Highest solo and duel performances saved in this browser</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Top 10"
            className="inline-flex h-10 w-10 items-center justify-center rounded-lg border border-[#D4A843]/20 text-[#D7D0C3] hover:bg-[#1E1B24]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-4 max-h-[60vh] overflow-y-auto">
          {entries.length === 0 ? (
            <div className="py-12 text-center text-sm text-[#A79E8D]">
              No matches recorded yet. Finish a game to claim the top spot on the marquee.
            </div>
          ) : (
            <table className="w-full text-left text-sm">
              <thead>
                <tr className="border-b border-[#D4A843]/15 text-xs text-[#A79E8D]">
                  <th className="py-2.5 pr-3 font-medium">Rank</th>
                  <th className="py-2.5 pr-3 font-medium">Player</th>
                  <th className="py-2.5 pr-3 font-medium">Mode · Difficulty</th>
                  <th className="py-2.5 pr-3 text-right font-medium">Accuracy</th>
                  <th className="py-2.5 text-right font-medium">Score</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#D4A843]/10">
                {entries.map((entry, idx) => (
                  <tr key={entry.id} className="text-[#EDE7DA]">
                    <td className="py-3 pr-3 font-mono-nums text-xs text-[#E5B84B]">#{idx + 1}</td>
                    <td className="py-3 pr-3 font-medium">{entry.playerName}</td>
                    <td className="py-3 pr-3 text-xs text-[#A79E8D]">
                      {entry.mode === 'daily' ? 'Daily 25' : entry.mode === 'duel' ? 'Two Players' : 'One Player'} ·{' '}
                      {entry.difficulty}
                    </td>
                    <td className="py-3 pr-3 text-right font-mono-nums text-xs text-[#B8B0A0]">
                      {entry.accuracy}%
                    </td>
                    <td className="py-3 text-right font-mono-nums font-semibold text-[#F5D77F]">
                      {entry.score}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      </div>
    </div>
  );
};

interface QuoteStudioModalProps {
  customQuotes: QuoteItem[];
  onAddQuote: (q: QuoteItem) => void;
  onDeleteQuote: (id: string) => void;
  onImportQuotes: (quotes: QuoteItem[]) => void;
  onClose: () => void;
}

export const QuoteStudioModal: React.FC<QuoteStudioModalProps> = ({
  customQuotes,
  onAddQuote,
  onDeleteQuote,
  onImportQuotes,
  onClose,
}) => {
  const [quoteText, setQuoteText] = useState('');
  const [subCategory, setSubCategory] = useState<SubCategory>('Movies');
  const [show, setShow] = useState('');
  const [character, setCharacter] = useState('');
  const [aliases, setAliases] = useState('');
  const [year, setYear] = useState('1995');
  const [difficulty, setDifficulty] = useState<Difficulty>('Easy');
  const [contextLine, setContextLine] = useState('');
  const [statusMessage, setStatusMessage] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!quoteText.trim() || !show.trim() || !character.trim()) {
      setStatusMessage('Please fill in the quote, movie or show, and character.');
      return;
    }

    const newQuote: QuoteItem = {
      id: `custom-${Date.now()}`,
      quote: quoteText.trim(),
      category: subCategory === 'Movies' ? 'Movies' : 'Television',
      subCategory,
      show: show.trim(),
      character: character.trim(),
      characterAliases: aliases
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean),
      year: year.trim() || 'Classic',
      difficulty,
      contextLine: contextLine.trim() || undefined,
      isCustom: true,
    };

    onAddQuote(newQuote);
    setQuoteText('');
    setShow('');
    setCharacter('');
    setAliases('');
    setContextLine('');
    setStatusMessage('Quote added to your playable deck.');
  };

  const handleExport = () => {
    const blob = new Blob([JSON.stringify(customQuotes, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'quote-challenge-custom-quotes.json';
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleImport = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const parsed = JSON.parse(String(reader.result));
        if (Array.isArray(parsed)) {
          const valid = parsed.filter((item) => item.quote && item.show && item.character);
          onImportQuotes(valid);
          setStatusMessage(`Imported ${valid.length} custom quotes.`);
        }
      } catch {
        setStatusMessage('Invalid JSON backup file.');
      }
    };
    reader.readAsText(file);
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4"
      role="dialog"
      aria-modal="true"
      aria-label="Quote Studio"
    >
      <div className="w-full max-w-3xl rounded-2xl border border-[#D4A843]/35 bg-[#141218] p-6 shadow-2xl">
        <div className="flex items-center justify-between border-b border-[#D4A843]/15 pb-4">
          <div>
            <h2 className="font-display text-2xl font-semibold text-[#F5F2EB]">Add Your Own Quotes</h2>
            <p className="mt-0.5 text-xs text-[#A79E8D]">
              Saved locally in this browser. Export a JSON backup anytime.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Quote Studio"
            className="inline-flex h-10 w-10 items-center justify-center rounded-lg border border-[#D4A843]/20 text-[#D7D0C3] hover:bg-[#1E1B24]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-5 grid max-h-[70vh] grid-cols-1 gap-6 overflow-y-auto md:grid-cols-12">
          <form onSubmit={handleSubmit} className="space-y-3.5 md:col-span-7">
            <div>
              <label htmlFor="custom-quote" className="mb-1 block text-xs font-medium text-rose-300">
                Quote
              </label>
              <textarea
                id="custom-quote"
                rows={2}
                value={quoteText}
                onChange={(e) => setQuoteText(e.target.value)}
                placeholder="Enter the exact spoken line..."
                className="w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] p-3 text-sm text-[#F5F2EB] placeholder-[#6E675C] focus:border-[#E5B84B] focus:outline-none"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label htmlFor="custom-sub" className="mb-1 block text-xs font-medium text-rose-300">
                  Category
                </label>
                <select
                  id="custom-sub"
                  value={subCategory}
                  onChange={(e) => setSubCategory(e.target.value as SubCategory)}
                  className="h-10 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3 text-sm text-[#F5F2EB] focus:border-[#E5B84B] focus:outline-none"
                >
                  <option value="Movies">Movies</option>
                  <option value="Sitcoms">TV · Sitcoms</option>
                  <option value="Daytime TV">TV · Daytime TV</option>
                  <option value="Cartoons">TV · Cartoons</option>
                  <option value="Drama & Sci-Fi">TV · Drama &amp; Sci-Fi</option>
                </select>
              </div>
              <div>
                <label htmlFor="custom-diff" className="mb-1 block text-xs font-medium text-rose-300">
                  Difficulty
                </label>
                <select
                  id="custom-diff"
                  value={difficulty}
                  onChange={(e) => setDifficulty(e.target.value as Difficulty)}
                  className="h-10 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3 text-sm text-[#F5F2EB] focus:border-[#E5B84B] focus:outline-none"
                >
                  <option value="Easy">Easy</option>
                  <option value="Medium">Medium</option>
                  <option value="Hard">Hard</option>
                  <option value="Showstopper">Showstopper</option>
                </select>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label htmlFor="custom-show" className="mb-1 block text-xs font-medium text-rose-300">
                  Movie or Show
                </label>
                <input
                  id="custom-show"
                  type="text"
                  value={show}
                  onChange={(e) => setShow(e.target.value)}
                  placeholder="e.g. Star Trek"
                  className="h-10 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3 text-sm text-[#F5F2EB] placeholder-[#6E675C] focus:border-[#E5B84B] focus:outline-none"
                />
              </div>
              <div>
                <label htmlFor="custom-char" className="mb-1 block text-xs font-medium text-rose-300">
                  Character
                </label>
                <input
                  id="custom-char"
                  type="text"
                  value={character}
                  onChange={(e) => setCharacter(e.target.value)}
                  placeholder="e.g. Captain Kirk"
                  className="h-10 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3 text-sm text-[#F5F2EB] placeholder-[#6E675C] focus:border-[#E5B84B] focus:outline-none"
                />
              </div>
            </div>

            <div className="grid grid-cols-3 gap-3">
              <div className="col-span-2">
                <label htmlFor="custom-aliases" className="mb-1 block text-xs font-medium text-[#A79E8D]">
                  Character aliases (optional)
                </label>
                <input
                  id="custom-aliases"
                  type="text"
                  value={aliases}
                  onChange={(e) => setAliases(e.target.value)}
                  placeholder="Separate with commas"
                  className="h-10 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3 text-sm text-[#F5F2EB] placeholder-[#6E675C] focus:border-[#E5B84B] focus:outline-none"
                />
              </div>
              <div>
                <label htmlFor="custom-year" className="mb-1 block text-xs font-medium text-[#A79E8D]">
                  Year
                </label>
                <input
                  id="custom-year"
                  type="text"
                  value={year}
                  onChange={(e) => setYear(e.target.value)}
                  placeholder="1995"
                  className="h-10 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3 text-sm text-[#F5F2EB] focus:border-[#E5B84B] focus:outline-none"
                />
              </div>
            </div>

            <div>
              <label htmlFor="custom-context" className="mb-1 block text-xs font-medium text-[#A79E8D]">
                Line before or after (optional +1 bonus)
              </label>
              <input
                id="custom-context"
                type="text"
                value={contextLine}
                onChange={(e) => setContextLine(e.target.value)}
                placeholder="Optional surrounding line"
                className="h-10 w-full rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3 text-sm text-[#F5F2EB] placeholder-[#6E675C] focus:border-[#E5B84B] focus:outline-none"
              />
            </div>

            {statusMessage && <p className="text-xs text-[#E5B84B]">{statusMessage}</p>}

            <button
              type="submit"
              className="h-11 w-full rounded-xl bg-rose-600 px-4 text-sm font-semibold text-white transition-colors hover:bg-rose-500"
            >
              Add Quote
            </button>
          </form>

          {/* Saved custom quotes & backup controls */}
          <div className="flex flex-col justify-between border-t border-[#D4A843]/15 pt-4 md:col-span-5 md:border-t-0 md:border-l md:pl-5 md:pt-0">
            <div>
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-[#E5B84B]">Your Custom Deck ({customQuotes.length})</span>
              </div>

              <div className="mt-3 max-h-64 space-y-2.5 overflow-y-auto pr-1">
                {customQuotes.length === 0 ? (
                  <p className="text-xs text-[#8D8576]">No browser-added quotes yet.</p>
                ) : (
                  customQuotes.map((q) => (
                    <div
                      key={q.id}
                      className="flex items-start justify-between gap-2 rounded-lg border border-[#D4A843]/15 bg-[#0B0A0E] p-3"
                    >
                      <div className="min-w-0">
                        <p className="truncate text-xs font-medium text-[#F5F2EB]">&ldquo;{q.quote}&rdquo;</p>
                        <p className="mt-0.5 text-[11px] text-[#A79E8D]">
                          {q.show} · {q.character}
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={() => onDeleteQuote(q.id)}
                        aria-label={`Delete quote from ${q.show}`}
                        className="shrink-0 p-1 text-[#8D8576] hover:text-rose-400"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  ))
                )}
              </div>
            </div>

            <div className="mt-4 flex items-center gap-2 border-t border-[#D4A843]/15 pt-4">
              <button
                type="button"
                onClick={handleExport}
                disabled={customQuotes.length === 0}
                className="inline-flex h-9 flex-1 items-center justify-center gap-1.5 rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3 text-xs font-medium text-[#EDE7DA] hover:bg-[#1E1B24] disabled:opacity-40"
              >
                <Download className="h-3.5 w-3.5" />
                <span>Export</span>
              </button>
              <label className="inline-flex h-9 flex-1 cursor-pointer items-center justify-center gap-1.5 rounded-lg border border-[#D4A843]/25 bg-[#0B0A0E] px-3 text-xs font-medium text-[#EDE7DA] hover:bg-[#1E1B24]">
                <Upload className="h-3.5 w-3.5" />
                <span>Import</span>
                <input type="file" accept="application/json" onChange={handleImport} className="sr-only" />
              </label>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

interface AchievementsModalProps {
  unlockedIds: string[];
  onClose: () => void;
}

export const AchievementsModal: React.FC<AchievementsModalProps> = ({ unlockedIds, onClose }) => {
  const unlockedSet = new Set(unlockedIds);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4"
      role="dialog"
      aria-modal="true"
      aria-label="Theater Trophy Wall"
    >
      <div className="w-full max-w-3xl rounded-2xl border border-[#D4A843]/35 bg-[#141218] p-6 shadow-2xl">
        <div className="flex items-center justify-between border-b border-[#D4A843]/15 pb-4">
          <div>
            <h2 className="font-display text-2xl font-semibold text-[#F5F2EB]">Featured on the Wall</h2>
            <p className="mt-0.5 text-xs text-[#A79E8D]">
              Launch milestones &amp; category honors ({unlockedIds.length} of {ACHIEVEMENTS.length} unlocked)
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Trophy Wall"
            className="inline-flex h-10 w-10 items-center justify-center rounded-lg border border-[#D4A843]/20 text-[#D7D0C3] hover:bg-[#1E1B24]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-5 grid max-h-[65vh] grid-cols-1 gap-3.5 overflow-y-auto sm:grid-cols-2">
          {ACHIEVEMENTS.map((ach) => {
            const unlocked = unlockedSet.has(ach.id);
            return (
              <div
                key={ach.id}
                className={`flex items-center gap-4 rounded-xl border p-4 transition-colors ${
                  unlocked
                    ? 'border-[#E5B84B]/55 bg-[#1C1814]'
                    : 'border-[#D4A843]/15 bg-[#0E0C12] opacity-65'
                }`}
              >
                {/* Bespoke SVG Theater Plaque Emblem */}
                <svg viewBox="0 0 56 68" className="h-16 w-14 shrink-0" aria-hidden="true">
                  <rect
                    x="2"
                    y="2"
                    width="52"
                    height="64"
                    rx="6"
                    fill={unlocked ? '#231A10' : '#121016'}
                    stroke={unlocked ? '#E5B84B' : '#4A4439'}
                    strokeWidth="1.5"
                  />
                  <circle
                    cx="28"
                    cy="28"
                    r="14"
                    fill={unlocked ? '#E11D48' : '#26222E'}
                    fillOpacity={unlocked ? 0.25 : 0.4}
                    stroke={unlocked ? '#E5B84B' : '#585043'}
                    strokeWidth="1.2"
                  />
                  <path
                    d="M28 18 L30.5 24.5 L37.5 24.5 L32 28.5 L34 35.5 L28 31.5 L22 35.5 L24 28.5 L18.5 24.5 L25.5 24.5 Z"
                    fill={unlocked ? '#F5D77F' : '#585043'}
                  />
                  <line x1="12" y1="52" x2="44" y2="52" stroke={unlocked ? '#D4A843' : '#3A342B'} strokeWidth="1" />
                </svg>

                <div className="min-w-0 flex-1">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-medium text-[#E5B84B]">{ach.subtitle}</span>
                    {unlocked && <Check className="h-4 w-4 shrink-0 text-emerald-400" />}
                  </div>
                  <div className="mt-0.5 text-sm font-semibold text-[#F5F2EB]">{ach.title}</div>
                  <p className="mt-1 text-xs text-[#A79E8D]">{ach.description}</p>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
};

import React from 'react';

export const MarqueeBackdrop: React.FC = () => {
  return (
    <div className="pointer-events-none fixed inset-0 overflow-hidden bg-[#0A090D]" aria-hidden="true">
      {/* Subtle theater velvet side drapes */}
      <div
        className="absolute inset-y-0 left-0 w-24 md:w-44 opacity-50"
        style={{
          background:
            'repeating-linear-gradient(90deg, rgba(120, 12, 34, 0.22) 0px, rgba(18, 8, 14, 0.45) 18px, rgba(10, 9, 13, 0) 36px)',
        }}
      />
      <div
        className="absolute inset-y-0 right-0 w-24 md:w-44 opacity-50"
        style={{
          background:
            'repeating-linear-gradient(270deg, rgba(120, 12, 34, 0.22) 0px, rgba(18, 8, 14, 0.45) 18px, rgba(10, 9, 13, 0) 36px)',
        }}
      />

      {/* Drifting stage spotlights */}
      <div
        className="animate-spotlight-left absolute -top-32 left-1/4 h-[680px] w-[440px] -translate-x-1/2 rounded-full blur-3xl"
        style={{
          background:
            'radial-gradient(ellipse at top, rgba(229, 184, 75, 0.16) 0%, rgba(225, 29, 72, 0.06) 45%, transparent 75%)',
        }}
      />
      <div
        className="animate-spotlight-right absolute -top-24 right-1/4 h-[640px] w-[420px] translate-x-1/2 rounded-full blur-3xl"
        style={{
          background:
            'radial-gradient(ellipse at top, rgba(225, 29, 72, 0.14) 0%, rgba(229, 184, 75, 0.05) 45%, transparent 75%)',
        }}
      />

      {/* Art-deco proscenium hairline frame */}
      <svg
        className="absolute inset-4 h-[calc(100%-2rem)] w-[calc(100%-2rem)] opacity-30"
        viewBox="0 0 1400 900"
        preserveAspectRatio="none"
        fill="none"
      >
        <rect x="8" y="8" width="1384" height="884" rx="16" stroke="#D4A843" strokeWidth="1" strokeOpacity="0.45" />
        <rect x="18" y="18" width="1364" height="864" rx="12" stroke="#D4A843" strokeWidth="0.75" strokeOpacity="0.22" />
        <path d="M8 64 H64 V8" stroke="#E5B84B" strokeWidth="1.5" strokeOpacity="0.55" />
        <path d="M1392 64 H1336 V8" stroke="#E5B84B" strokeWidth="1.5" strokeOpacity="0.55" />
        <path d="M8 836 H64 V892" stroke="#E5B84B" strokeWidth="1.5" strokeOpacity="0.55" />
        <path d="M1392 836 H1336 V892" stroke="#E5B84B" strokeWidth="1.5" strokeOpacity="0.55" />
      </svg>

      {/* Bottom stage floor vignette */}
      <div
        className="absolute inset-x-0 bottom-0 h-48"
        style={{
          background: 'linear-gradient(to top, rgba(10, 9, 13, 0.95) 0%, transparent 100%)',
        }}
      />
    </div>
  );
};

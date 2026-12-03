import React, { useEffect, useState } from 'react';
import { motion } from 'motion/react';
import { SoundSceneLogo } from './BrandVisuals';

interface LaunchGlassAnimationProps {
  onComplete: () => void;
}

interface ShardTransform {
  polygon: string;
  dx: number;
  dy: number;
  rotate: number;
  scale: number;
  delay: number;
}

/**
 * Outer glass pane tessellation (pure glass backdrop without text,
 * so the background pane shatters independently from the fractured letters).
 */
const BACKDROP_SHARDS: Array<ShardTransform & { id: number; edge: string }> = [
  {
    id: 0,
    polygon: '0% 0%, 36% 0%, 42% 34%, 20% 40%, 0% 30%',
    dx: -190,
    dy: -180,
    rotate: -36,
    scale: 0.76,
    delay: 0.01,
    edge: 'rgba(255,255,255,0.38)',
  },
  {
    id: 1,
    polygon: '36% 0%, 67% 0%, 58% 32%, 49% 47%, 42% 34%',
    dx: 14,
    dy: -225,
    rotate: 18,
    scale: 0.8,
    delay: 0.02,
    edge: 'rgba(64,217,255,0.45)',
  },
  {
    id: 2,
    polygon: '67% 0%, 100% 0%, 100% 32%, 76% 38%, 58% 32%',
    dx: 195,
    dy: -185,
    rotate: 40,
    scale: 0.75,
    delay: 0.01,
    edge: 'rgba(255,255,255,0.36)',
  },
  {
    id: 3,
    polygon: '0% 30%, 20% 40%, 31% 50%, 16% 60%, 0% 65%',
    dx: -225,
    dy: -20,
    rotate: -44,
    scale: 0.72,
    delay: 0.03,
    edge: 'rgba(64,217,255,0.42)',
  },
  {
    id: 4,
    polygon: '20% 40%, 42% 34%, 49% 47%, 31% 50%',
    dx: -135,
    dy: -95,
    rotate: -30,
    scale: 0.84,
    delay: 0.0,
    edge: 'rgba(255,255,255,0.55)',
  },
  {
    id: 5,
    polygon: '58% 32%, 76% 38%, 69% 50%, 49% 47%',
    dx: 138,
    dy: -90,
    rotate: 32,
    scale: 0.84,
    delay: 0.0,
    edge: 'rgba(64,217,255,0.55)',
  },
  {
    id: 6,
    polygon: '76% 38%, 100% 32%, 100% 64%, 82% 58%, 69% 50%',
    dx: 225,
    dy: -12,
    rotate: 46,
    scale: 0.72,
    delay: 0.02,
    edge: 'rgba(255,255,255,0.36)',
  },
  {
    id: 7,
    polygon: '31% 50%, 49% 47%, 44% 65%, 23% 61%',
    dx: -120,
    dy: 105,
    rotate: -34,
    scale: 0.82,
    delay: 0.01,
    edge: 'rgba(64,217,255,0.52)',
  },
  {
    id: 8,
    polygon: '49% 47%, 69% 50%, 74% 62%, 56% 66%',
    dx: 126,
    dy: 112,
    rotate: 36,
    scale: 0.82,
    delay: 0.01,
    edge: 'rgba(255,255,255,0.52)',
  },
  {
    id: 9,
    polygon: '0% 65%, 23% 61%, 32% 84%, 0% 100%',
    dx: -190,
    dy: 195,
    rotate: -50,
    scale: 0.72,
    delay: 0.03,
    edge: 'rgba(255,255,255,0.34)',
  },
  {
    id: 10,
    polygon: '23% 61%, 44% 65%, 51% 78%, 43% 100%, 0% 100%, 32% 84%',
    dx: -78,
    dy: 235,
    rotate: -25,
    scale: 0.76,
    delay: 0.04,
    edge: 'rgba(64,217,255,0.4)',
  },
  {
    id: 11,
    polygon: '44% 65%, 56% 66%, 72% 85%, 100% 100%, 43% 100%, 51% 78%',
    dx: 84,
    dy: 240,
    rotate: 28,
    scale: 0.75,
    delay: 0.04,
    edge: 'rgba(255,255,255,0.36)',
  },
  {
    id: 12,
    polygon: '56% 66%, 74% 62%, 82% 58%, 100% 64%, 100% 100%, 72% 85%',
    dx: 205,
    dy: 195,
    rotate: 48,
    scale: 0.72,
    delay: 0.03,
    edge: 'rgba(64,217,255,0.38)',
  },
];

/**
 * 4-piece radial fracture cut for the SoundScene emblem above the wordmark.
 */
const LOGO_SHARDS: ShardTransform[] = [
  { polygon: '0% 0%, 58% 0%, 48% 52%, 0% 44%', dx: -95, dy: -115, rotate: -48, scale: 0.85, delay: 0.0 },
  { polygon: '58% 0%, 100% 0%, 100% 54%, 48% 52%', dx: 105, dy: -105, rotate: 42, scale: 0.85, delay: 0.01 },
  { polygon: '0% 44%, 48% 52%, 44% 100%, 0% 100%', dx: -110, dy: 65, rotate: -62, scale: 0.82, delay: 0.02 },
  { polygon: '48% 52%, 100% 54%, 100% 100%, 44% 100%', dx: 98, dy: 78, rotate: 56, scale: 0.82, delay: 0.01 },
];

/**
 * 4 distinct fracture patterns (each cutting a single letter into 4 interlocking pieces)
 * so every letter of "SoundScene" splits apart into separate shards flying in different directions.
 */
const LETTER_SHARD_PATTERNS: ShardTransform[][] = [
  // Pattern A: diagonal cross + off-center X
  [
    { polygon: '0% 0%, 64% 0%, 44% 48%, 0% 42%', dx: -115, dy: -135, rotate: -54, scale: 0.82, delay: 0.0 },
    { polygon: '64% 0%, 100% 0%, 100% 56%, 44% 48%', dx: 92, dy: -145, rotate: 46, scale: 0.84, delay: 0.01 },
    { polygon: '0% 42%, 44% 48%, 52% 100%, 0% 100%', dx: -125, dy: 120, rotate: -68, scale: 0.78, delay: 0.02 },
    { polygon: '44% 48%, 100% 56%, 100% 100%, 52% 100%', dx: 118, dy: 135, rotate: 64, scale: 0.8, delay: 0.01 },
  ],
  // Pattern B: vertical wedge + split base
  [
    { polygon: '0% 0%, 48% 0%, 54% 55%, 0% 62%', dx: -95, dy: -110, rotate: -42, scale: 0.85, delay: 0.01 },
    { polygon: '48% 0%, 100% 0%, 100% 38%, 54% 55%', dx: 120, dy: -128, rotate: 58, scale: 0.82, delay: 0.0 },
    { polygon: '54% 55%, 100% 38%, 100% 100%, 42% 100%', dx: 132, dy: 115, rotate: 72, scale: 0.78, delay: 0.02 },
    { polygon: '0% 62%, 54% 55%, 42% 100%, 0% 100%', dx: -72, dy: 155, rotate: -52, scale: 0.8, delay: 0.01 },
  ],
  // Pattern C: crystal crown + radial lower split
  [
    { polygon: '0% 0%, 100% 0%, 66% 42%, 28% 36%', dx: 15, dy: -165, rotate: 24, scale: 0.84, delay: 0.0 },
    { polygon: '0% 0%, 28% 36%, 46% 68%, 0% 100%', dx: -145, dy: 42, rotate: -74, scale: 0.8, delay: 0.01 },
    { polygon: '100% 0%, 100% 100%, 56% 72%, 66% 42%', dx: 148, dy: 38, rotate: 68, scale: 0.8, delay: 0.01 },
    { polygon: '28% 36%, 66% 42%, 56% 72%, 100% 100%, 0% 100%, 46% 68%', dx: -18, dy: 170, rotate: -34, scale: 0.78, delay: 0.02 },
  ],
  // Pattern D: lightning zigzag cut
  [
    { polygon: '0% 0%, 54% 0%, 34% 50%, 0% 46%', dx: -110, dy: -148, rotate: -62, scale: 0.82, delay: 0.0 },
    { polygon: '54% 0%, 100% 0%, 100% 50%, 62% 46%, 34% 50%', dx: 115, dy: -118, rotate: 52, scale: 0.84, delay: 0.02 },
    { polygon: '0% 46%, 34% 50%, 62% 46%, 40% 100%, 0% 100%', dx: -95, dy: 142, rotate: -48, scale: 0.8, delay: 0.01 },
    { polygon: '62% 46%, 100% 50%, 100% 100%, 40% 100%', dx: 135, dy: 148, rotate: 76, scale: 0.78, delay: 0.0 },
  ],
];

const BRAND_LETTERS = [
  { char: 'S', isAccent: false, patternIdx: 0, biasX: -95, biasY: -20 },
  { char: 'o', isAccent: false, patternIdx: 1, biasX: -70, biasY: 12 },
  { char: 'u', isAccent: false, patternIdx: 2, biasX: -48, biasY: -18 },
  { char: 'n', isAccent: false, patternIdx: 3, biasX: -26, biasY: 14 },
  { char: 'd', isAccent: false, patternIdx: 0, biasX: -8, biasY: -14 },
  { char: 'S', isAccent: true, patternIdx: 2, biasX: 12, biasY: 16 },
  { char: 'c', isAccent: true, patternIdx: 3, biasX: 34, biasY: -16 },
  { char: 'e', isAccent: true, patternIdx: 1, biasX: 56, biasY: 14 },
  { char: 'n', isAccent: true, patternIdx: 0, biasX: 78, biasY: -18 },
  { char: 'e', isAccent: true, patternIdx: 3, biasX: 102, biasY: 12 },
];

const MICRO_SPLINTERS = [
  { id: 0, size: 11, dx: -165, dy: -125, rot: 145, x: '26%', y: '48%' },
  { id: 1, size: 9, dx: 175, dy: -135, rot: -170, x: '74%', y: '47%' },
  { id: 2, size: 13, dx: -185, dy: 55, rot: -120, x: '34%', y: '51%' },
  { id: 3, size: 10, dx: 185, dy: 70, rot: 165, x: '66%', y: '50%' },
  { id: 4, size: 11, dx: -65, dy: -175, rot: 110, x: '46%', y: '46%' },
  { id: 5, size: 8, dx: 70, dy: -165, rot: -95, x: '54%', y: '46%' },
  { id: 6, size: 12, dx: -105, dy: 165, rot: -150, x: '42%', y: '53%' },
  { id: 7, size: 10, dx: 115, dy: 170, rot: 135, x: '58%', y: '53%' },
  { id: 8, size: 8, dx: 18, dy: 198, rot: 185, x: '50%', y: '54%' },
  { id: 9, size: 9, dx: -210, dy: -65, rot: -195, x: '22%', y: '49%' },
  { id: 10, size: 7, dx: 215, dy: -55, rot: 210, x: '78%', y: '49%' },
  { id: 11, size: 9, dx: -30, dy: -195, rot: -130, x: '50%', y: '44%' },
];

type LaunchStage = 'intact' | 'cracking' | 'shattering' | 'reduced-exit';

export function LaunchGlassAnimation({ onComplete }: LaunchGlassAnimationProps) {
  const [stage, setStage] = useState<LaunchStage>('intact');

  useEffect(() => {
    const prefersReduced =
      typeof window !== 'undefined' &&
      window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;

    if (prefersReduced) {
      const fadeTimer = window.setTimeout(() => setStage('reduced-exit'), 350);
      const doneTimer = window.setTimeout(onComplete, 700);
      return () => {
        window.clearTimeout(fadeTimer);
        window.clearTimeout(doneTimer);
      };
    }

    const crackTimer = window.setTimeout(() => setStage('cracking'), 650);
    const shatterTimer = window.setTimeout(() => setStage('shattering'), 980);
    const completeTimer = window.setTimeout(onComplete, 2150);

    return () => {
      window.clearTimeout(crackTimer);
      window.clearTimeout(shatterTimer);
      window.clearTimeout(completeTimer);
    };
  }, [onComplete]);

  const isCracking = stage === 'cracking';
  const isShattering = stage === 'shattering';
  const isReducedExit = stage === 'reduced-exit';

  return (
    <div
      role="status"
      aria-label="SoundScene launch animation"
      className={`absolute inset-0 z-50 overflow-hidden select-none ${
        isShattering ? 'pointer-events-none' : 'pointer-events-auto'
      }`}
    >
      {/* Backing dark glass scrim that dissolves as shards scatter */}
      <motion.div
        initial={{ opacity: 1 }}
        animate={{ opacity: isShattering || isReducedExit ? 0 : 1 }}
        transition={{ duration: isShattering ? 0.55 : 0.35, ease: 'easeOut' }}
        className="absolute inset-0 bg-[#080D18]"
      />

      {/* Skip control before shatter */}
      {!isShattering && !isReducedExit && (
        <button
          type="button"
          onClick={onComplete}
          className="absolute top-3 right-3 z-40 min-h-[44px] px-3 rounded-xl text-xs font-semibold text-[#9AA8C7] hover:text-white transition-colors cursor-pointer"
        >
          Skip
        </button>
      )}

      {/* Layer 1: Shattering outer glass pane */}
      <motion.div
        animate={
          isCracking
            ? { x: [0, -4, 4, -2, 2, 0], y: [0, 2, -2, 1, 0] }
            : { x: 0, y: 0 }
        }
        transition={{ duration: 0.22 }}
        className="absolute inset-0"
      >
        {BACKDROP_SHARDS.map((shard) => (
          <motion.div
            key={shard.id}
            initial={{ opacity: 1, x: 0, y: 0, rotate: 0, scale: 1 }}
            animate={
              isShattering
                ? {
                    x: shard.dx,
                    y: shard.dy + 90,
                    rotate: shard.rotate,
                    scale: shard.scale,
                    opacity: 0,
                  }
                : isReducedExit
                  ? { opacity: 0 }
                  : { x: 0, y: 0, rotate: 0, scale: 1, opacity: 1 }
            }
            transition={{
              duration: isShattering ? 0.95 : 0.3,
              delay: isShattering ? shard.delay : 0,
              ease: [0.16, 1, 0.3, 1],
            }}
            style={{
              clipPath: `polygon(${shard.polygon})`,
              willChange: 'transform, opacity',
            }}
            className="absolute inset-0"
          >
            <div
              className="absolute inset-0"
              style={{
                background:
                  'radial-gradient(circle at 50% 48%, rgba(37,139,255,0.20) 0%, rgba(16,24,41,0.92) 55%, rgba(8,13,24,0.98) 100%)',
                boxShadow: `inset 0 0 0 1px ${shard.edge}`,
              }}
            />
            <div
              className="absolute inset-0 opacity-30"
              style={{
                background:
                  'linear-gradient(125deg, transparent 28%, rgba(64,217,255,0.18) 46%, rgba(255,255,255,0.22) 48%, transparent 56%)',
              }}
            />
          </motion.div>
        ))}
      </motion.div>

      {/* Layer 2: Shattering Emblem + Per-Letter Fractured "SoundScene" Wordmark */}
      <motion.div
        animate={
          isCracking
            ? { x: [0, -3, 4, -3, 2, 0], y: [0, 2, -2, 1, 0] }
            : { x: 0, y: 0 }
        }
        transition={{ duration: 0.22 }}
        className="absolute inset-0 flex flex-col items-center justify-center px-4 text-center pb-6 pointer-events-none"
      >
        <motion.div
          initial={{ scale: 0.88, opacity: 0 }}
          animate={{ scale: 1, opacity: isReducedExit ? 0 : 1 }}
          transition={{ duration: 0.42, ease: [0.16, 1, 0.3, 1] }}
          className="flex flex-col items-center gap-3.5 max-w-full"
        >
          {/* Fractured SoundScene Logo (splits into 4 flying quarters) */}
          <div className="relative w-16 h-16">
            {!isShattering && (
              <div className="absolute -inset-3 rounded-full bg-[#258BFF]/25 blur-xl" />
            )}
            {LOGO_SHARDS.map((shard, idx) => (
              <motion.div
                key={idx}
                initial={{ x: 0, y: 0, rotate: 0, scale: 1, opacity: 1 }}
                animate={
                  isShattering
                    ? {
                        x: shard.dx,
                        y: shard.dy + 45,
                        rotate: shard.rotate,
                        scale: shard.scale,
                        opacity: 0,
                      }
                    : { x: 0, y: 0, rotate: 0, scale: 1, opacity: 1 }
                }
                transition={{
                  duration: 0.92,
                  delay: shard.delay,
                  ease: [0.16, 1, 0.3, 1],
                }}
                style={{
                  clipPath: `polygon(${shard.polygon})`,
                  willChange: 'transform, opacity',
                }}
                className="absolute inset-0 flex items-center justify-center"
              >
                <SoundSceneLogo size={64} />
              </motion.div>
            ))}
          </div>

          {/* Per-Letter Shattering Wordmark: every letter breaks into 4 separate flying pieces */}
          <h1
            aria-label="SoundScene"
            className="text-4xl min-[380px]:text-5xl font-extrabold tracking-tight leading-none inline-flex items-center justify-center max-w-full"
          >
            {BRAND_LETTERS.map((letter, letterIdx) => {
              const pieces = LETTER_SHARD_PATTERNS[letter.patternIdx];
              return (
                <span
                  key={`${letter.char}-${letterIdx}`}
                  aria-hidden="true"
                  className="relative inline-block"
                >
                  {/* Invisible baseline glyph preserves exact kerning & letter width */}
                  <span className="opacity-0 select-none">{letter.char}</span>

                  {/* 4 clipped fragments of this exact letter */}
                  {pieces.map((piece, pieceIdx) => (
                    <motion.span
                      key={pieceIdx}
                      initial={{ x: 0, y: 0, rotate: 0, scale: 1, opacity: 1 }}
                      animate={
                        isShattering
                          ? {
                              x: piece.dx + letter.biasX,
                              y: piece.dy + letter.biasY + 55,
                              rotate: piece.rotate,
                              scale: piece.scale,
                              opacity: 0,
                            }
                          : { x: 0, y: 0, rotate: 0, scale: 1, opacity: 1 }
                      }
                      transition={{
                        duration: 0.98,
                        delay: piece.delay + (letterIdx % 3) * 0.012,
                        ease: [0.16, 1, 0.3, 1],
                      }}
                      style={{
                        clipPath: `polygon(${piece.polygon})`,
                        willChange: 'transform, opacity',
                        textShadow: isCracking
                          ? '0 0 12px rgba(64,217,255,0.65)'
                          : 'none',
                      }}
                      className={`absolute inset-0 flex items-center justify-center ${
                        letter.isAccent
                          ? 'text-[#40D9FF]'
                          : 'text-white'
                      }`}
                    >
                      {letter.char}
                    </motion.span>
                  ))}
                </span>
              );
            })}
          </h1>

          {/* Subtitle fractures cleanly outward */}
          <motion.p
            animate={
              isShattering
                ? { y: 42, scale: 0.92, opacity: 0 }
                : { y: 0, scale: 1, opacity: 1 }
            }
            transition={{ duration: 0.45, ease: 'easeOut' }}
            className="text-xs font-medium text-[#9AA8C7] tracking-wide"
          >
            Music &amp; Cinema Recognition
          </motion.p>
        </motion.div>
      </motion.div>

      {/* Luminous Fracture Web SVG across the letters & pane during crack */}
      <motion.svg
        viewBox="0 0 400 700"
        preserveAspectRatio="none"
        aria-hidden="true"
        initial={{ opacity: 0 }}
        animate={{ opacity: isCracking ? 1 : 0 }}
        transition={{ duration: isCracking ? 0.14 : 0.22 }}
        className="absolute inset-0 w-full h-full pointer-events-none"
      >
        <g stroke="#E6F4FF" strokeWidth="1.6" strokeLinecap="round" fill="none" opacity="0.95">
          {/* Primary cracks radiating across the glass */}
          <path d="M200 336 L164 217 L136 0" />
          <path d="M200 336 L232 210 L264 0" />
          <path d="M200 336 L128 343 L0 434" />
          <path d="M200 336 L272 343 L400 441" />
          <path d="M200 336 L176 448 L168 700" />
          <path d="M200 336 L224 455 L200 546 L168 700" />
          {/* Fine cracks slicing directly across the SoundScene letters */}
          <path d="M92 316 L124 356 L156 320 L188 354 L218 318 L252 358 L286 322 L316 354" stroke="#40D9FF" strokeWidth="1.3" />
          <path d="M110 358 L142 314 M172 316 L194 360 M234 316 L262 358 M290 318 L308 358" stroke="#FFFFFF" strokeWidth="1.2" />
          {/* Secondary radial spiderweb */}
          <path d="M164 217 L96 266 L0 196" />
          <path d="M232 210 L296 259 L400 210" />
          <path d="M128 343 L100 420 L120 574 L0 700" />
          <path d="M272 343 L292 427 L280 588 L400 700" />
        </g>
        <circle cx="200" cy="336" r="5" fill="#FFFFFF" opacity={isCracking ? 0.95 : 0} />
      </motion.svg>

      {/* Impact Shockwave Ring */}
      <motion.div
        aria-hidden="true"
        initial={{ scale: 0.2, opacity: 0 }}
        animate={
          isCracking
            ? { scale: 1.55, opacity: [0, 0.85, 0] }
            : isShattering
              ? { scale: 2.35, opacity: 0 }
              : { scale: 0.2, opacity: 0 }
        }
        transition={{ duration: 0.42, ease: 'easeOut' }}
        className="absolute left-1/2 top-[48%] -translate-x-1/2 -translate-y-1/2 w-40 h-40 rounded-full border-2 border-[#40D9FF]/80 pointer-events-none"
      />

      {/* Flying Micro Crystal Splinters */}
      {MICRO_SPLINTERS.map((splinter) => (
        <motion.div
          key={splinter.id}
          aria-hidden="true"
          style={{
            left: splinter.x,
            top: splinter.y,
            width: splinter.size,
            height: splinter.size,
            clipPath: 'polygon(50% 0%, 100% 72%, 14% 100%)',
          }}
          initial={{ opacity: 0, x: 0, y: 0, rotate: 0, scale: 0.5 }}
          animate={
            isShattering
              ? {
                  opacity: [0, 0.95, 0],
                  x: splinter.dx,
                  y: splinter.dy + 70,
                  rotate: splinter.rot,
                  scale: [1, 1.15, 0.4],
                }
              : { opacity: 0 }
          }
          transition={{ duration: 0.82, ease: [0.16, 1, 0.3, 1] }}
          className="absolute bg-gradient-to-br from-white via-[#40D9FF] to-[#258BFF] pointer-events-none"
        />
      ))}
    </div>
  );
}

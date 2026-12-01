'use strict';

/**
 * NEON PONG v2.1 — Edición Play Store (100% libre de marcas registradas).
 * - Modo Torneo principal (4 rondas), Partida Rápida, 2 Jugadores (multitáctil) y Supervivencia.
 * - 10 Arenas originales con 10 pistas musicales procedurales (Web Audio API) y 8 Estelas.
 * - 8 Orbes de Poder activables por modo con Guía de Orbes ([!]) integrada.
 * - Remate (Smash), Barra de Poder (+34%), Súper Golpe ("Pelota Furiosa"), Hit-Stop,
 *   Misiones Diarias (4/día de un pool de 16), 10 Rangos XP (NV. 1–50+) y 12 Trofeos.
 * - Protección térmica: fondos/sprites en offscreen canvas, cero shadowBlur, 60 FPS, DPR <= 1.5.
 */
(() => {
  // ==========================================================
  //  Constantes
  // ==========================================================
  const W = 960;
  const H = 600;
  const PADDLE_W = 14;
  const PADDLE_H = 100;
  const PADDLE_BIG_H = 142;
  const PADDLE_SMALL_H = 72;
  const PADDLE_MARGIN = 28;
  const BALL_R = 8;
  const QUICK_WIN_SCORE = 7;
  const TOURNAMENT_WIN_SCORE = 5;
  const BALL_START_SPEED = 430;
  const BALL_MAX_SPEED = 1150;
  const BALL_SPEEDUP = 1.06;
  const MAX_BOUNCE_ANGLE = Math.PI * 0.3;
  const PLAYER_SPEED = 640;
  const PLAYER_POINTER_SPEED = 2400;
  const COUNTDOWN_TIME = 3;
  const SURVIVAL_RESERVE_COUNTDOWN = 2;

  // Remate (Smash), Barra de Poder y Súper Golpe (Pelota Furiosa)
  const MAX_LUNGE_X = 24;
  const SMASH_FORWARD_SPEED = 230;
  const SMASH_FORWARD_DISP = 16;
  const SMASH_FORWARD_WINDOW = 0.18;
  const SMASH_SWIPE_SPEED = 740;
  const SMASH_SWIPE_DIST = 26;
  const SMASH_SWIPE_WINDOW = 0.14;
  const SMASH_PADDLE_VY = 360;
  const SMASH_EDGE_REL = 0.68;
  const SMASH_SPEED_MULT = 1.26;
  const SMASH_MIN_SPEED = 720;
  const SMASH_MAX_SPEED = 1320;
  const SMASH_CURVE_BASE = 265;
  const SMASH_CURVE_COMBO = 325;
  const SMASH_EMBER_INTERVAL = 0.032;

  const POWER_PER_SMASH = 34; // 3 Smash -> 100%
  const FURIOUS_SPEED_MULT = 1.72;
  const FURIOUS_MIN_SPEED = 1380;
  const FURIOUS_MAX_SPEED = 1660;
  const FURIOUS_CURVE_ACCEL = 165;
  const FURIOUS_EMBER_INTERVAL = 0.016;
  const SERVE_MAX_ANGLE = 0.30; // >= 95% velocidad horizontal en saques

  // Modo Supervivencia y Orbes de Poder
  const SURVIVAL_HITS_PER_LEVEL = 5;
  const ORB_RADIUS = 18;
  const ORB_SPAWN_MIN = 6.0;
  const ORB_SPAWN_MAX = 9.5;
  const ORB_BIG_DURATION = 7.5;
  const ORB_SHRINK_DURATION = 6.5;
  const ORB_FREEZE_DURATION = 4.5;
  const DAILY_MISSION_COUNT = 4;

  // Persistencia localStorage
  const STORAGE_KEYS = {
    legacyMuted: 'neonpong-muted',
    sfxMuted: 'neonpong-sfx-muted',
    musicMuted: 'neonpong-music-muted',
    difficulty: 'neonpong-difficulty',
    survivalBest: 'neonpong-survival-best',
    tournament: 'neonpong-tournament',
    unlockedSkins: 'neonpong-unlocked-skins',
    equippedSkin: 'neonpong-equipped-skin',
    tournamentUseSkin: 'neonpong-tournament-use-skin',
    unlockedTrails: 'neonpong-unlocked-trails',
    equippedTrail: 'neonpong-equipped-trail',
    records: 'neonpong-records',
    trophies: 'neonpong-trophies',
    profile: 'neonpong-profile',
    daily: 'neonpong-daily',
    settings: 'neonpong-settings',
    onboarded: 'neonpong-onboarded',
  };

  const MODES = {
    TOURNAMENT: 'tournament',
    VS_AI: 'vs-ai',
    TWO_P: '2p',
    SURVIVAL: 'survival',
  };

  // Límites térmicos, de rendimiento y memoria
  const MAX_FPS = 60;
  const FRAME_INTERVAL = 1000 / MAX_FPS;
  const FRAME_TOLERANCE = 1.0;
  const MAX_DPR = 1.5;
  const SPRITE_SCALE = 1.5;
  const MAX_PARTICLES = 72;
  const TRAIL_LENGTH = 14;
  const MAX_CALLOUTS = 4;
  const MAX_RINGS = 8;

  const COLOR_IDX_PLAYER = 0;
  const COLOR_IDX_AI = 1;
  const COLOR_IDX_ACCENT = 2;
  const COLOR_IDX_SMASH_ORANGE = 3;
  const COLOR_IDX_SMASH_RED = 4;

  // ==========================================================
  //  10 Skins / Canchas (100% originales y libres de copyright)
  // ==========================================================
  const SKIN_ORDER = [
    'neon', 'retro89', 'fireice', 'voltcity',
    'synthsunset', 'codegrid', 'abyss', 'volcano', 'sakura', 'royal',
  ];

  // Migración limpia de IDs antiguos si el usuario ya tenía progreso guardado
  const LEGACY_SKIN_MAP = {
    cyber2099: 'voltcity',
    matrixgrid: 'codegrid',
  };

  function normalizeSkinId(id) {
    const mapped = LEGACY_SKIN_MAP[id] || id;
    return SKINS[mapped] ? mapped : null;
  }

  const SKINS = {
    neon: {
      id: 'neon', name: 'Neón Clásico', arenaTitle: 'Arena Neón', themeColor: '#0b0f19', price: 0,
      unlockHint: 'Desbloqueada desde el inicio',
      styleDesc: 'Fondo nocturno con líneas cian y magenta',
      pixelated: false, previewBg: 'linear-gradient(90deg, #0b0f19 0%, #11192e 50%, #0b0f19 100%)',
      playerColor: '#22d3ee', aiColor: '#f472b6', ballColor: '#f8fafc',
      ballGlowInner: '#e0f2fe', ballGlowMid: 'rgba(165, 243, 252, 0.58)',
      ballGlowOuter: 'rgba(34, 211, 238, 0.18)', ballGlowFade: 'rgba(34, 211, 238, 0)',
      trailInner: 'rgba(165, 243, 252, 0.95)', trailMid: 'rgba(34, 211, 238, 0.45)', trailFade: 'rgba(34, 211, 238, 0)',
      digitFill: '#a78bfa', digitStrokeOuter: 'rgba(167, 139, 250, 0.16)',
      digitStrokeMid: 'rgba(167, 139, 250, 0.34)', digitStrokeInner: 'rgba(237, 233, 254, 0.75)',
      serveText: 'rgba(226, 232, 240, 0.72)', calloutStroke: 'rgba(11, 15, 25, 0.88)',
      particles: ['#22d3ee', '#f472b6', '#a78bfa', '#fb923c', '#ef4444'],
    },
    retro89: {
      id: 'retro89', name: 'Retro Portátil 89', arenaTitle: 'Retro Portátil 89', themeColor: '#8bac0f', price: 0,
      unlockHint: 'Ganá la Ronda 2 (Semifinal) del Torneo',
      styleDesc: 'Paleta verde oliva monocromática estilo 8 bits',
      pixelated: true, previewBg: 'linear-gradient(90deg, #9bbc0f 0%, #8bac0f 50%, #9bbc0f 100%)',
      playerColor: '#0f380f', aiColor: '#306230', ballColor: '#0f380f',
      ballGlowInner: '#306230', ballGlowMid: 'rgba(48, 98, 48, 0.45)',
      ballGlowOuter: 'rgba(15, 56, 15, 0.15)', ballGlowFade: 'rgba(15, 56, 15, 0)',
      trailInner: 'rgba(48, 98, 48, 0.85)', trailMid: 'rgba(48, 98, 48, 0.4)', trailFade: 'rgba(139, 172, 15, 0)',
      digitFill: '#0f380f', digitStrokeOuter: 'rgba(139, 172, 15, 0.5)',
      digitStrokeMid: 'rgba(48, 98, 48, 0.45)', digitStrokeInner: '#9bbc0f',
      serveText: '#0f380f', calloutStroke: 'rgba(155, 188, 15, 0.92)',
      particles: ['#0f380f', '#306230', '#306230', '#ea580c', '#dc2626'],
    },
    fireice: {
      id: 'fireice', name: 'Fuego vs. Hielo', arenaTitle: 'Fuego vs. Hielo', themeColor: '#13090c', price: 0,
      unlockHint: 'Ganá la Ronda 3 (Final) del Torneo',
      styleDesc: 'Mitad izquierda volcánica y mitad derecha glacial',
      pixelated: false, previewBg: 'linear-gradient(90deg, #431407 0%, #7c2d12 47%, #0c4a6e 53%, #082f49 100%)',
      playerColor: '#f97316', aiColor: '#38bdf8', ballColor: '#fffbeb',
      ballGlowInner: '#fef3c7', ballGlowMid: 'rgba(251, 146, 60, 0.52)',
      ballGlowOuter: 'rgba(56, 189, 248, 0.24)', ballGlowFade: 'rgba(56, 189, 248, 0)',
      trailInner: 'rgba(254, 215, 170, 0.95)', trailMid: 'rgba(56, 189, 248, 0.45)', trailFade: 'rgba(56, 189, 248, 0)',
      digitFill: '#fdba74', digitStrokeOuter: 'rgba(249, 115, 22, 0.2)',
      digitStrokeMid: 'rgba(56, 189, 248, 0.35)', digitStrokeInner: 'rgba(255, 251, 235, 0.82)',
      serveText: 'rgba(241, 245, 249, 0.8)', calloutStroke: 'rgba(15, 7, 10, 0.9)',
      particles: ['#fb923c', '#38bdf8', '#fde047', '#fb923c', '#ef4444'],
    },
    voltcity: {
      id: 'voltcity', name: 'Metrópolis Volt', arenaTitle: 'Metrópolis Volt', themeColor: '#100720', price: 0,
      unlockHint: 'Ganá el Torneo completo (Ronda 4)',
      styleDesc: 'Violeta nocturno, amarillo eléctrico y grilla geométrica',
      pixelated: false, previewBg: 'linear-gradient(90deg, #1b0b38 0%, #2e1065 50%, #0f172a 100%)',
      playerColor: '#facc15', aiColor: '#06b6d4', ballColor: '#fef9c3',
      ballGlowInner: '#fef08a', ballGlowMid: 'rgba(250, 204, 21, 0.56)',
      ballGlowOuter: 'rgba(6, 182, 212, 0.25)', ballGlowFade: 'rgba(6, 182, 212, 0)',
      trailInner: 'rgba(254, 240, 138, 0.96)', trailMid: 'rgba(6, 182, 212, 0.48)', trailFade: 'rgba(232, 121, 249, 0)',
      digitFill: '#facc15', digitStrokeOuter: 'rgba(232, 121, 249, 0.22)',
      digitStrokeMid: 'rgba(6, 182, 212, 0.38)', digitStrokeInner: 'rgba(254, 249, 195, 0.85)',
      serveText: 'rgba(254, 240, 138, 0.82)', calloutStroke: 'rgba(16, 7, 32, 0.92)',
      particles: ['#facc15', '#06b6d4', '#e879f9', '#fb923c', '#ef4444'],
    },
    synthsunset: {
      id: 'synthsunset', name: 'Atardecer Synth', arenaTitle: 'Atardecer Synth', themeColor: '#1c0b24', price: 250,
      unlockHint: 'Comprá en Tienda por 250 ◈',
      styleDesc: 'Horizonte retro violeta, sol dorado y líneas coral',
      pixelated: false, previewBg: 'linear-gradient(90deg, #3b0764 0%, #9d174d 50%, #f59e0b 100%)',
      playerColor: '#fb7185', aiColor: '#fbbf24', ballColor: '#fff1f2',
      ballGlowInner: '#fecdd3', ballGlowMid: 'rgba(251, 113, 133, 0.58)',
      ballGlowOuter: 'rgba(251, 191, 36, 0.26)', ballGlowFade: 'rgba(251, 191, 36, 0)',
      trailInner: 'rgba(254, 205, 211, 0.95)', trailMid: 'rgba(251, 113, 133, 0.5)', trailFade: 'rgba(251, 191, 36, 0)',
      digitFill: '#fbbf24', digitStrokeOuter: 'rgba(251, 113, 133, 0.24)',
      digitStrokeMid: 'rgba(251, 191, 36, 0.36)', digitStrokeInner: '#fff1f2',
      serveText: 'rgba(255, 241, 242, 0.82)', calloutStroke: 'rgba(28, 11, 36, 0.9)',
      particles: ['#fb7185', '#fbbf24', '#f472b6', '#fb923c', '#ef4444'],
    },
    codegrid: {
      id: 'codegrid', name: 'Pulso Esmeralda', arenaTitle: 'Pulso Esmeralda', themeColor: '#031008', price: 350,
      unlockHint: 'Comprá en Tienda por 350 ◈',
      styleDesc: 'Terminal digital fósforo verde y pulsos esmeralda',
      pixelated: false, previewBg: 'linear-gradient(90deg, #021409 0%, #064e3b 50%, #021409 100%)',
      playerColor: '#22c55e', aiColor: '#84cc16', ballColor: '#dcfce7',
      ballGlowInner: '#bbf7d0', ballGlowMid: 'rgba(34, 197, 94, 0.6)',
      ballGlowOuter: 'rgba(132, 204, 22, 0.24)', ballGlowFade: 'rgba(132, 204, 22, 0)',
      trailInner: 'rgba(187, 247, 208, 0.95)', trailMid: 'rgba(34, 197, 94, 0.48)', trailFade: 'rgba(34, 197, 94, 0)',
      digitFill: '#4ade80', digitStrokeOuter: 'rgba(34, 197, 94, 0.2)',
      digitStrokeMid: 'rgba(132, 204, 22, 0.35)', digitStrokeInner: '#dcfce7',
      serveText: 'rgba(220, 252, 231, 0.8)', calloutStroke: 'rgba(3, 16, 8, 0.92)',
      particles: ['#22c55e', '#84cc16', '#10b981', '#fb923c', '#ef4444'],
    },
    abyss: {
      id: 'abyss', name: 'Abismo Oceánico', arenaTitle: 'Abismo Oceánico', themeColor: '#041526', price: 450,
      unlockHint: 'Comprá en Tienda por 450 ◈',
      styleDesc: 'Profundidad abisal con ondas turquesa bioluminiscentes',
      pixelated: false, previewBg: 'linear-gradient(90deg, #041526 0%, #0f4c5c 50%, #062c43 100%)',
      playerColor: '#14b8a6', aiColor: '#38bdf8', ballColor: '#ecfeff',
      ballGlowInner: '#ccfbf1', ballGlowMid: 'rgba(20, 184, 166, 0.56)',
      ballGlowOuter: 'rgba(56, 189, 248, 0.24)', ballGlowFade: 'rgba(56, 189, 248, 0)',
      trailInner: 'rgba(204, 251, 241, 0.95)', trailMid: 'rgba(20, 184, 166, 0.5)', trailFade: 'rgba(20, 184, 166, 0)',
      digitFill: '#5eead4', digitStrokeOuter: 'rgba(20, 184, 166, 0.22)',
      digitStrokeMid: 'rgba(56, 189, 248, 0.35)', digitStrokeInner: '#ecfeff',
      serveText: 'rgba(204, 251, 241, 0.82)', calloutStroke: 'rgba(4, 21, 38, 0.92)',
      particles: ['#14b8a6', '#38bdf8', '#2dd4bf', '#fb923c', '#ef4444'],
    },
    volcano: {
      id: 'volcano', name: 'Cráter Solar', arenaTitle: 'Cráter Solar', themeColor: '#1a0705', price: 550,
      unlockHint: 'Comprá en Tienda por 550 ◈',
      styleDesc: 'Obsidiana volcánica con anillos de magma y oro incandescente',
      pixelated: false, previewBg: 'linear-gradient(90deg, #2b0905 0%, #7c2d12 50%, #2b0905 100%)',
      playerColor: '#f97316', aiColor: '#facc15', ballColor: '#fff7ed',
      ballGlowInner: '#fed7aa', ballGlowMid: 'rgba(249, 115, 22, 0.6)',
      ballGlowOuter: 'rgba(239, 68, 68, 0.28)', ballGlowFade: 'rgba(239, 68, 68, 0)',
      trailInner: 'rgba(254, 215, 170, 0.95)', trailMid: 'rgba(249, 115, 22, 0.52)', trailFade: 'rgba(239, 68, 68, 0)',
      digitFill: '#fdba74', digitStrokeOuter: 'rgba(239, 68, 68, 0.25)',
      digitStrokeMid: 'rgba(249, 115, 22, 0.4)', digitStrokeInner: '#fff7ed',
      serveText: 'rgba(255, 247, 237, 0.84)', calloutStroke: 'rgba(26, 7, 5, 0.92)',
      particles: ['#f97316', '#facc15', '#ef4444', '#fb923c', '#ef4444'],
    },
    sakura: {
      id: 'sakura', name: 'Jardín Zen', arenaTitle: 'Jardín Zen', themeColor: '#1b1024', price: 650,
      unlockHint: 'Comprá en Tienda por 650 ◈',
      styleDesc: 'Crepúsculo índigo con pétalos rosa cerezo y acentos dorados',
      pixelated: false, previewBg: 'linear-gradient(90deg, #271535 0%, #6b2152 50%, #271535 100%)',
      playerColor: '#f9a8d4', aiColor: '#fde68a', ballColor: '#fdf2f8',
      ballGlowInner: '#fce7f3', ballGlowMid: 'rgba(249, 168, 212, 0.56)',
      ballGlowOuter: 'rgba(253, 230, 138, 0.25)', ballGlowFade: 'rgba(253, 230, 138, 0)',
      trailInner: 'rgba(252, 231, 243, 0.95)', trailMid: 'rgba(249, 168, 212, 0.48)', trailFade: 'rgba(249, 168, 212, 0)',
      digitFill: '#f9a8d4', digitStrokeOuter: 'rgba(244, 114, 182, 0.22)',
      digitStrokeMid: 'rgba(253, 230, 138, 0.35)', digitStrokeInner: '#fdf2f8',
      serveText: 'rgba(253, 242, 248, 0.82)', calloutStroke: 'rgba(27, 16, 36, 0.92)',
      particles: ['#f9a8d4', '#fde68a', '#f472b6', '#fb923c', '#ef4444'],
    },
    royal: {
      id: 'royal', name: 'Palacio Dorado', arenaTitle: 'Palacio Dorado', themeColor: '#0d0b08', price: 900,
      unlockHint: 'Comprá en Tienda por 900 ◈',
      styleDesc: 'Ébano elegante con líneas geométricas de oro y marfil',
      pixelated: false, previewBg: 'linear-gradient(90deg, #17120a 0%, #78350f 50%, #17120a 100%)',
      playerColor: '#f59e0b', aiColor: '#fef08a', ballColor: '#fffbeb',
      ballGlowInner: '#fef3c7', ballGlowMid: 'rgba(245, 158, 11, 0.6)',
      ballGlowOuter: 'rgba(254, 240, 138, 0.25)', ballGlowFade: 'rgba(254, 240, 138, 0)',
      trailInner: 'rgba(254, 249, 195, 0.96)', trailMid: 'rgba(245, 158, 11, 0.55)', trailFade: 'rgba(245, 158, 11, 0)',
      digitFill: '#fcd34d', digitStrokeOuter: 'rgba(245, 158, 11, 0.24)',
      digitStrokeMid: 'rgba(254, 240, 138, 0.38)', digitStrokeInner: '#fffbeb',
      serveText: 'rgba(255, 251, 235, 0.85)', calloutStroke: 'rgba(13, 11, 8, 0.94)',
      particles: ['#f59e0b', '#fef08a', '#fbbf24', '#fb923c', '#ef4444'],
    },
  };

  // ==========================================================
  //  8 Estelas de Pelota desbloqueables
  // ==========================================================
  const TRAIL_ORDER = ['classic', 'prism', 'pixel', 'frost', 'venom', 'gold', 'plasma', 'eclipse'];
  const TRAILS = {
    classic: { id: 'classic', name: 'Estela Clásica', price: 0, desc: 'Se adapta automáticamente a la cancha activa', previewBg: 'linear-gradient(90deg, #0b0f19, #22d3ee, #f472b6)' },
    prism:   { id: 'prism', name: 'Prisma Neón', price: 120, desc: 'Destellos multicolores vibrantes en cada rebote', previewBg: 'linear-gradient(90deg, #22d3ee, #a78bfa, #f472b6, #facc15)' },
    pixel:   { id: 'pixel', name: 'Cubos 8-Bit', price: 160, desc: 'Estela geométrica de píxeles sólidos arcade', previewBg: 'repeating-linear-gradient(90deg, #22d3ee 0 12px, #0b0f19 12px 20px)' },
    frost:   { id: 'frost', name: 'Cristal Helado', price: 220, desc: 'Rastro glacial blanco y azul celeste', previewBg: 'linear-gradient(90deg, #0c4a6e, #38bdf8, #e0f2fe)' },
    venom:   { id: 'venom', name: 'Ácido Neón', price: 280, desc: 'Estela fosforescente verde eléctrico', previewBg: 'linear-gradient(90deg, #052e16, #22c55e, #bef264)' },
    gold:    { id: 'gold', name: 'Polvo Dorado', price: 350, desc: 'Rastro luminoso de oro para campeones', previewBg: 'linear-gradient(90deg, #422006, #f59e0b, #fef08a)' },
    plasma:  { id: 'plasma', name: 'Plasma Violeta', price: 450, desc: 'Núcleo púrpura y magenta de alta energía', previewBg: 'linear-gradient(90deg, #2e1065, #a855f7, #f472b6)' },
    eclipse: { id: 'eclipse', name: 'Eclipse Solar', price: 600, desc: 'Aura oscura rodeada de anillos dorados', previewBg: 'linear-gradient(90deg, #09090b, #d97706, #fef08a, #09090b)' },
  };

  // ==========================================================
  //  Torneo, Dificultades, 12 Trofeos, 16 Misiones y 8 Orbes
  // ==========================================================
  const TOURNAMENT_ROUNDS = [
    {
      index: 0, stageName: 'CUARTOS DE FINAL', shortName: 'Cuartos', skin: 'neon',
      rivalName: 'Centinela Neón', aiStyle: 'IA Inicial · Velocidad moderada y margen amplio', unlockSkin: null,
      ai: { maxSpeed: 310, accel: 1900, reaction: 0.32, error: 74, edgeAim: 0.0, wallAnticipation: 0.25, mistakeChance: 0.11 },
    },
    {
      index: 1, stageName: 'SEMIFINAL', shortName: 'Semifinal', skin: 'retro89',
      rivalName: 'Táctico 89', aiStyle: 'IA Táctica · Más veloz y busca ángulos con los bordes', unlockSkin: 'retro89',
      ai: { maxSpeed: 425, accel: 2900, reaction: 0.20, error: 42, edgeAim: 0.55, wallAnticipation: 0.55, mistakeChance: 0.08 },
    },
    {
      index: 2, stageName: 'FINAL', shortName: 'Final', skin: 'fireice',
      rivalName: 'Titán Térmico', aiStyle: 'IA Agresiva · Reacción rápida y anticipa rebotes en pared', unlockSkin: 'fireice',
      ai: { maxSpeed: 530, accel: 4000, reaction: 0.12, error: 24, edgeAim: 0.72, wallAnticipation: 0.92, mistakeChance: 0.06 },
    },
    {
      index: 3, stageName: 'GRAN CAMPEÓN', shortName: 'Campeón', skin: 'voltcity',
      rivalName: 'Maestro Volt', aiStyle: 'IA Maestra · Reflejos altos y lectura fina con margen humano', unlockSkin: 'voltcity',
      ai: { maxSpeed: 620, accel: 4800, reaction: 0.08, error: 18, edgeAim: 0.85, wallAnticipation: 1.0, mistakeChance: 0.07 },
    },
  ];

  const DIFFICULTY = {
    easy:   { label: 'FÁCIL',   maxSpeed: 300, accel: 1800, reaction: 0.34, error: 80, edgeAim: 0.0, wallAnticipation: 0.3, mistakeChance: 0.10 },
    normal: { label: 'NORMAL',  maxSpeed: 430, accel: 2800, reaction: 0.20, error: 46, edgeAim: 0.35, wallAnticipation: 0.75, mistakeChance: 0.08 },
    hard:   { label: 'DIFÍCIL', maxSpeed: 570, accel: 4200, reaction: 0.10, error: 24, edgeAim: 0.70, wallAnticipation: 1.0, mistakeChance: 0.05 },
  };

  const TROPHIES = [
    { id: 'first_champion', name: 'Primer Campeón', desc: 'Ganá 1 torneo completo', icon: '★', metric: 'tournamentsWon', target: 1 },
    { id: 'clean_sheet', name: 'Valla Invicta', desc: 'Ganá un partido sin recibir ningún punto', icon: '◆', metric: 'cleanSheet', target: 1 },
    { id: 'unstoppable', name: 'Imparable', desc: 'Conseguí una racha de 5 victorias seguidas', icon: '⚡', metric: 'bestWinStreak', target: 5 },
    { id: 'total_fury', name: 'Furia Total', desc: 'Conectá 10 Súper Golpes acumulados', icon: '▲', metric: 'totalSuperShots', target: 10 },
    { id: 'ping_pong_legend', name: 'Leyenda del Ping Pong', desc: 'Ganá 3 torneos completos', icon: '♛', metric: 'tournamentsWon', target: 3 },
    { id: 'rally_master', name: 'Maestro del Peloteo', desc: 'Lográ un peloteo de 20 golpes en un punto', icon: '∞', metric: 'maxRally', target: 20 },
    { id: 'orb_hunter', name: 'Cazador de Orbes', desc: 'Recogé 25 Orbes de Poder acumulados', icon: '◎', metric: 'totalOrbs', target: 25 },
    { id: 'smash_king', name: 'Rey del Smash', desc: 'Conectá 50 golpes Smash acumulados', icon: '✦', metric: 'totalSmashes', target: 50 },
    { id: 'survivor_pro', name: 'Superviviente Pro', desc: 'Alcanzá 25 golpes en Modo Supervivencia', icon: '🔥', metric: 'survivalBest', target: 25 },
    { id: 'high_rank', name: 'Rango Veterano', desc: 'Alcanzá el Nivel 10 de jugador', icon: '⬆', metric: 'playerLevel', target: 10 },
    { id: 'collector', name: 'Coleccionista', desc: 'Desbloqueá las 10 canchas/skins', icon: '◈', metric: 'skinsCount', target: SKIN_ORDER.length },
    { id: 'daily_hero', name: 'Constancia Neón', desc: 'Completá todas las Misiones Diarias en un día', icon: '☀', metric: 'dailyComplete', target: 1 },
  ];

  // 16 Misiones en el pool rotativo (4 activas cada día)
  const MISSION_POOL = [
    { id: 'smash_6', metric: 'smash', title: 'Conectá 6 golpes Smash', target: 6, reward: 75 },
    { id: 'smash_12', metric: 'smash', title: 'Conectá 12 golpes Smash', target: 12, reward: 120 },
    { id: 'furious_2', metric: 'furious', title: 'Lanzá 2 Pelotas Furiosas', target: 2, reward: 95 },
    { id: 'furious_4', metric: 'furious', title: 'Lanzá 4 Pelotas Furiosas', target: 4, reward: 145 },
    { id: 'wins_2', metric: 'wins', title: 'Ganá 2 partidos', target: 2, reward: 100 },
    { id: 'wins_4', metric: 'wins', title: 'Ganá 4 partidos', target: 4, reward: 150 },
    { id: 'points_15', metric: 'points', title: 'Anotá 15 puntos totales', target: 15, reward: 80 },
    { id: 'points_30', metric: 'points', title: 'Anotá 30 puntos totales', target: 30, reward: 130 },
    { id: 'rally_10', metric: 'rally', title: 'Lográ un peloteo de 10 golpes', target: 10, reward: 85, isPeak: true },
    { id: 'rally_16', metric: 'rally', title: 'Lográ un peloteo de 16 golpes', target: 16, reward: 135, isPeak: true },
    { id: 'orbs_3', metric: 'orbs', title: 'Recogé 3 Orbes de Poder', target: 3, reward: 80 },
    { id: 'orbs_7', metric: 'orbs', title: 'Recogé 7 Orbes de Poder', target: 7, reward: 130 },
    { id: 'matches_3', metric: 'matches', title: 'Jugá 3 partidas completas', target: 3, reward: 85 },
    { id: 'tourney_1', metric: 'tourneyWin', title: 'Ganá 1 ronda del Torneo', target: 1, reward: 95 },
    { id: 'survival_12', metric: 'survivalRun', title: 'Lográ 12 golpes en Supervivencia', target: 12, reward: 110, isPeak: true },
    { id: 'shield_1', metric: 'shieldSave', title: 'Bloqueá 1 gol con Escudo Trasero', target: 1, reward: 100 },
  ];

  // 8 Orbes de Poder
  const ORB_TYPES = [
    { type: 'big', symbol: '+', color: '#22c55e', name: 'Paleta Gigante', label: '¡PALETA GIGANTE!', desc: 'Agranda tu paleta un +42% durante 7.5 segundos.' },
    { type: 'shield', symbol: '◆', color: '#38bdf8', name: 'Escudo Trasero', label: '¡ESCUDO ACTIVO!', desc: 'Barrera detrás de tu arco que bloquea 1 gol y devuelve la pelota.' },
    { type: 'charge', symbol: '⚡', color: '#facc15', name: 'Sobrecarga', label: '¡+50% PODER!', desc: 'Carga +50% instantáneo en tu Barra de Poder.' },
    { type: 'shrink', symbol: '−', color: '#f472b6', name: 'Rival Encogido', label: '¡RIVAL ENCOGIDO!', desc: 'Reduce la paleta de tu rival un 28% durante 6.5 segundos.' },
    { type: 'freeze', symbol: '❄', color: '#67e8f9', name: 'Hielo Rival', label: '¡RIVAL CONGELADO!', desc: 'Ralentiza al rival a la mitad de velocidad durante 4.5 segundos.' },
    { type: 'turbo', symbol: '»', color: '#fb923c', name: 'Bola Turbo', label: '¡BOLA TURBO!', desc: 'Dispara la pelota de golpe al arco rival con un +32% de velocidad.' },
    { type: 'magnet', symbol: '◎', color: '#c084fc', name: 'Curva Fantasma', label: '¡CURVA FANTASMA!', desc: 'Aplica una curva pronunciada e impredecible hacia el lado rival.' },
    { type: 'goldorb', symbol: '◈', color: '#fde047', name: 'Orbe Dorado', label: '¡+25 ◈ Y +25% PODER!', desc: 'Otorga +25 Monedas, +25 XP y +25% de Barra de Poder al instante.' },
  ];

  function getRankTitle(level) {
    if (level >= 42) return 'Leyenda Suprema';
    if (level >= 33) return 'Gran Maestro';
    if (level >= 26) return 'Élite Galáctica';
    if (level >= 20) return 'As de la Mesa';
    if (level >= 15) return 'Maestro Neón';
    if (level >= 11) return 'Veterano';
    if (level >= 8)  return 'Competidor';
    if (level >= 5)  return 'Aficionado';
    if (level >= 3)  return 'Aprendiz';
    return 'Novato';
  }

  function xpForLevel(level) {
    return 95 + Math.max(0, level - 1) * 40;
  }

  // ==========================================================
  //  Utilidades
  // ==========================================================
  const clamp = (v, min, max) => (v < min ? min : v > max ? max : v);
  const rand = (min, max) => min + Math.random() * (max - min);
  const midiToFreq = (midi) => 440 * Math.pow(2, (midi - 69) / 12);

  function getTodayKey() {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  function getYesterdayKey() {
    const d = new Date(Date.now() - 86400000);
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  function hashDateSeed(dateKey) {
    let h = 2166136261;
    for (let i = 0; i < dateKey.length; i++) {
      h ^= dateKey.charCodeAt(i);
      h = Math.imul(h, 16777619);
    }
    return h >>> 0;
  }

  function drawRoundedRectPath(targetCtx, x, y, w, h, r) {
    targetCtx.beginPath();
    targetCtx.moveTo(x + r, y);
    targetCtx.arcTo(x + w, y, x + w, y + h, r);
    targetCtx.arcTo(x + w, y + h, x, y + h, r);
    targetCtx.arcTo(x, y + h, x, y, r);
    targetCtx.arcTo(x, y, x + w, y, r);
    targetCtx.closePath();
  }

  function createOffscreen(logicalW, logicalH) {
    const c = document.createElement('canvas');
    c.width = Math.ceil(logicalW * SPRITE_SCALE);
    c.height = Math.ceil(logicalH * SPRITE_SCALE);
    const cctx = c.getContext('2d');
    cctx.setTransform(SPRITE_SCALE, 0, 0, SPRITE_SCALE, 0, 0);
    return { canvas: c, ctx: cctx };
  }

  // ==========================================================
  //  Sprites pre-renderizados por Skin (cero shadowBlur en runtime)
  // ==========================================================
  const BG_PAD = 16;
  const PADDLE_PAD = 18;
  const PADDLE_SPRITE_W = PADDLE_W + PADDLE_PAD * 2;
  const PADDLE_SPRITE_H = PADDLE_H + PADDLE_PAD * 2;
  const BALL_SPRITE_SIZE = 52;
  const BALL_SPRITE_HALF = BALL_SPRITE_SIZE / 2;
  const BALL_SMASH_SPRITE_SIZE = 62;
  const BALL_SMASH_SPRITE_HALF = BALL_SMASH_SPRITE_SIZE / 2;
  const COUNTDOWN_SPRITE_SIZE = 200;
  const COUNTDOWN_SPRITE_HALF = COUNTDOWN_SPRITE_SIZE / 2;

  function buildBackgroundSprite(skinId) {
    const { canvas: c, ctx: g } = createOffscreen(W + BG_PAD * 2, H + BG_PAD * 2);
    g.translate(BG_PAD, BG_PAD);

    if (skinId === 'retro89') {
      g.fillStyle = '#9bbc0f';
      g.fillRect(-BG_PAD, -BG_PAD, W + BG_PAD * 2, H + BG_PAD * 2);
      g.strokeStyle = 'rgba(139, 172, 15, 0.55)';
      g.lineWidth = 1;
      g.beginPath();
      for (let x = 0; x <= W; x += 20) { g.moveTo(x + 0.5, 0); g.lineTo(x + 0.5, H); }
      for (let y = 0; y <= H; y += 20) { g.moveTo(0, y + 0.5); g.lineTo(W, y + 0.5); }
      g.stroke();
      g.fillStyle = '#8bac0f';
      g.fillRect(0, 0, W, 10); g.fillRect(0, H - 10, W, 10);
      g.fillStyle = '#306230';
      g.fillRect(0, 0, W, 4); g.fillRect(0, H - 4, W, 4);
      g.strokeStyle = '#8bac0f'; g.lineWidth = 6; g.strokeRect(W / 2 - 64, H / 2 - 64, 128, 128);
      g.strokeStyle = '#306230'; g.lineWidth = 3; g.strokeRect(W / 2 - 52, H / 2 - 52, 104, 104);
      g.fillStyle = '#306230';
      for (let y = 14; y < H - 14; y += 28) g.fillRect(W / 2 - 4, y, 8, 16);
      g.fillStyle = '#0f380f';
      const corners = [[12, 12], [W - 20, 12], [12, H - 20], [W - 20, H - 20]];
      for (let i = 0; i < corners.length; i++) g.fillRect(corners[i][0], corners[i][1], 8, 8);
      return c;
    }

    if (skinId === 'fireice') {
      const fireGrad = g.createLinearGradient(0, 0, W / 2, H);
      fireGrad.addColorStop(0, '#230906'); fireGrad.addColorStop(0.55, '#190809'); fireGrad.addColorStop(1, '#14080e');
      g.fillStyle = fireGrad;
      g.fillRect(-BG_PAD, -BG_PAD, W / 2 + BG_PAD, H + BG_PAD * 2);

      const iceGrad = g.createLinearGradient(W / 2, 0, W, H);
      iceGrad.addColorStop(0, '#0b1424'); iceGrad.addColorStop(0.55, '#071c30'); iceGrad.addColorStop(1, '#062238');
      g.fillStyle = iceGrad;
      g.fillRect(W / 2, -BG_PAD, W / 2 + BG_PAD, H + BG_PAD * 2);

      const leftGlow = g.createRadialGradient(0, H / 2, 20, 0, H / 2, 340);
      leftGlow.addColorStop(0, 'rgba(249, 115, 22, 0.16)'); leftGlow.addColorStop(1, 'rgba(249, 115, 22, 0)');
      g.fillStyle = leftGlow; g.fillRect(0, 0, W / 2, H);

      const rightGlow = g.createRadialGradient(W, H / 2, 20, W, H / 2, 340);
      rightGlow.addColorStop(0, 'rgba(56, 189, 248, 0.16)'); rightGlow.addColorStop(1, 'rgba(56, 189, 248, 0)');
      g.fillStyle = rightGlow; g.fillRect(W / 2, 0, W / 2, H);

      g.strokeStyle = 'rgba(251, 146, 60, 0.065)'; g.lineWidth = 1; g.beginPath();
      for (let i = -H; i < W / 2; i += 44) {
        g.moveTo(Math.max(0, i), Math.max(0, -i));
        const endX = Math.min(W / 2, i + H);
        g.lineTo(endX, endX - i);
      }
      g.stroke();

      g.strokeStyle = 'rgba(56, 189, 248, 0.07)'; g.beginPath();
      for (let i = W / 2; i < W + H; i += 44) {
        const startX = Math.min(W, i); const startY = Math.max(0, i - W);
        const endX = Math.max(W / 2, i - H);
        g.moveTo(startX, startY); g.lineTo(endX, startY + (startX - endX));
      }
      g.stroke();

      g.lineWidth = 3;
      g.strokeStyle = 'rgba(249, 115, 22, 0.42)'; g.beginPath(); g.arc(W / 2, H / 2, 72, Math.PI * 0.5, Math.PI * 1.5); g.stroke();
      g.strokeStyle = 'rgba(56, 189, 248, 0.42)'; g.beginPath(); g.arc(W / 2, H / 2, 72, -Math.PI * 0.5, Math.PI * 0.5); g.stroke();

      for (let y = 8; y < H; y += 34) {
        g.fillStyle = 'rgba(249, 115, 22, 0.42)'; g.fillRect(W / 2 - 3, y, 3, 18);
        g.fillStyle = 'rgba(56, 189, 248, 0.42)'; g.fillRect(W / 2, y, 3, 18);
      }
      g.fillStyle = 'rgba(249, 115, 22, 0.45)'; g.fillRect(0, 0, W / 2, 3); g.fillRect(0, H - 3, W / 2, 3);
      g.fillStyle = 'rgba(56, 189, 248, 0.45)'; g.fillRect(W / 2, 0, W / 2, 3); g.fillRect(W / 2, H - 3, W / 2, 3);
      return c;
    }

    if (skinId === 'voltcity') {
      const bgGrad = g.createLinearGradient(0, 0, 0, H);
      bgGrad.addColorStop(0, '#14082a'); bgGrad.addColorStop(0.5, '#0e061d'); bgGrad.addColorStop(1, '#170a2e');
      g.fillStyle = bgGrad; g.fillRect(-BG_PAD, -BG_PAD, W + BG_PAD * 2, H + BG_PAD * 2);

      g.strokeStyle = 'rgba(6, 182, 212, 0.065)'; g.lineWidth = 1; g.beginPath();
      for (let x = 0; x <= W; x += 48) { g.moveTo(x + 0.5, 0); g.lineTo(x + 0.5, H); }
      for (let y = 0; y <= H; y += 48) { g.moveTo(0, y + 0.5); g.lineTo(W, y + 0.5); }
      g.stroke();

      g.strokeStyle = 'rgba(250, 204, 21, 0.045)'; g.beginPath();
      for (let x = 48; x < W; x += 96) {
        for (let y = 48; y < H; y += 96) {
          g.moveTo(x, y - 16); g.lineTo(x + 16, y); g.lineTo(x, y + 16); g.lineTo(x - 16, y); g.closePath();
        }
      }
      g.stroke();

      g.strokeStyle = 'rgba(250, 204, 21, 0.24)'; g.lineWidth = 2;
      g.beginPath(); g.moveTo(W / 2, H / 2 - 78); g.lineTo(W / 2 + 78, H / 2); g.lineTo(W / 2, H / 2 + 78); g.lineTo(W / 2 - 78, H / 2); g.closePath(); g.stroke();
      g.strokeStyle = 'rgba(6, 182, 212, 0.28)';
      g.beginPath(); g.moveTo(W / 2, H / 2 - 52); g.lineTo(W / 2 + 52, H / 2); g.lineTo(W / 2, H / 2 + 52); g.lineTo(W / 2 - 52, H / 2); g.closePath(); g.stroke();

      g.save(); g.strokeStyle = 'rgba(250, 204, 21, 0.34)'; g.lineWidth = 3; g.setLineDash([16, 14]);
      g.beginPath(); g.moveTo(W / 2, 0); g.lineTo(W / 2, H); g.stroke(); g.restore();

      g.strokeStyle = 'rgba(250, 204, 21, 0.42)'; g.lineWidth = 2.5; g.beginPath();
      g.moveTo(14, 42); g.lineTo(14, 14); g.lineTo(42, 14); g.moveTo(14, H - 42); g.lineTo(14, H - 14); g.lineTo(42, H - 14); g.stroke();
      g.strokeStyle = 'rgba(6, 182, 212, 0.42)'; g.beginPath();
      g.moveTo(W - 42, 14); g.lineTo(W - 14, 14); g.lineTo(W - 14, 42); g.moveTo(W - 42, H - 14); g.lineTo(W - 14, H - 14); g.lineTo(W - 14, H - 42); g.stroke();

      g.fillStyle = 'rgba(250, 204, 21, 0.45)'; g.fillRect(0, 0, W, 3);
      g.fillStyle = 'rgba(6, 182, 212, 0.45)'; g.fillRect(0, H - 3, W, 3);
      return c;
    }

    if (skinId === 'synthsunset') {
      const sky = g.createLinearGradient(0, 0, 0, H);
      sky.addColorStop(0, '#180624'); sky.addColorStop(0.55, '#2b0b38'); sky.addColorStop(1, '#3d1035');
      g.fillStyle = sky; g.fillRect(-BG_PAD, -BG_PAD, W + BG_PAD * 2, H + BG_PAD * 2);

      const sunGrad = g.createLinearGradient(W / 2, H / 2 - 90, W / 2, H / 2 + 90);
      sunGrad.addColorStop(0, 'rgba(251, 191, 36, 0.24)'); sunGrad.addColorStop(0.6, 'rgba(251, 113, 133, 0.20)'); sunGrad.addColorStop(1, 'rgba(192, 38, 211, 0.14)');
      g.fillStyle = sunGrad; g.beginPath(); g.arc(W / 2, H / 2, 92, 0, Math.PI * 2); g.fill();
      g.fillStyle = '#260a34';
      for (let sy = H / 2 + 12; sy < H / 2 + 90; sy += 16) g.fillRect(W / 2 - 96, sy, 192, 5);

      g.strokeStyle = 'rgba(251, 113, 133, 0.08)'; g.lineWidth = 1; g.beginPath();
      for (let x = 0; x <= W; x += 48) { g.moveTo(x + 0.5, 0); g.lineTo(x + 0.5, H); }
      for (let y = 0; y <= H; y += 48) { g.moveTo(0, y + 0.5); g.lineTo(W, y + 0.5); }
      g.stroke();

      g.save(); g.strokeStyle = 'rgba(251, 191, 36, 0.34)'; g.lineWidth = 3; g.setLineDash([16, 14]);
      g.beginPath(); g.moveTo(W / 2, 0); g.lineTo(W / 2, H); g.stroke(); g.restore();
      g.fillStyle = 'rgba(251, 113, 133, 0.5)'; g.fillRect(0, 0, W, 3);
      g.fillStyle = 'rgba(251, 191, 36, 0.5)'; g.fillRect(0, H - 3, W, 3);
      return c;
    }

    if (skinId === 'codegrid') {
      g.fillStyle = '#031008'; g.fillRect(-BG_PAD, -BG_PAD, W + BG_PAD * 2, H + BG_PAD * 2);
      g.strokeStyle = 'rgba(34, 197, 94, 0.08)'; g.lineWidth = 1; g.beginPath();
      for (let x = 0; x <= W; x += 32) { g.moveTo(x + 0.5, 0); g.lineTo(x + 0.5, H); }
      for (let y = 0; y <= H; y += 32) { g.moveTo(0, y + 0.5); g.lineTo(W, y + 0.5); }
      g.stroke();
      g.fillStyle = 'rgba(34, 197, 94, 0.09)';
      for (let x = 64; x < W; x += 96) {
        const top = ((x * 7) % 180) + 24;
        for (let k = 0; k < 5; k++) g.fillRect(x - 3, top + k * 22, 6, 12);
      }
      g.strokeStyle = 'rgba(34, 197, 94, 0.25)'; g.lineWidth = 2; g.beginPath(); g.arc(W / 2, H / 2, 72, 0, Math.PI * 2); g.stroke();
      g.save(); g.strokeStyle = 'rgba(132, 204, 22, 0.34)'; g.lineWidth = 3; g.setLineDash([12, 12]);
      g.beginPath(); g.moveTo(W / 2, 0); g.lineTo(W / 2, H); g.stroke(); g.restore();
      g.fillStyle = 'rgba(34, 197, 94, 0.5)'; g.fillRect(0, 0, W, 3);
      g.fillStyle = 'rgba(132, 204, 22, 0.5)'; g.fillRect(0, H - 3, W, 3);
      return c;
    }

    if (skinId === 'abyss') {
      const sea = g.createRadialGradient(W / 2, H / 2, 40, W / 2, H / 2, 540);
      sea.addColorStop(0, '#072a40'); sea.addColorStop(0.6, '#051c30'); sea.addColorStop(1, '#03111f');
      g.fillStyle = sea; g.fillRect(-BG_PAD, -BG_PAD, W + BG_PAD * 2, H + BG_PAD * 2);
      g.strokeStyle = 'rgba(20, 184, 166, 0.08)'; g.lineWidth = 1.5;
      for (let r = 70; r <= 420; r += 70) { g.beginPath(); g.arc(W / 2, H / 2, r, 0, Math.PI * 2); g.stroke(); }
      g.save(); g.strokeStyle = 'rgba(56, 189, 248, 0.28)'; g.lineWidth = 3; g.setLineDash([14, 18]);
      g.beginPath(); g.moveTo(W / 2, 0); g.lineTo(W / 2, H); g.stroke(); g.restore();
      g.fillStyle = 'rgba(20, 184, 166, 0.45)'; g.fillRect(0, 0, W, 3);
      g.fillStyle = 'rgba(56, 189, 248, 0.45)'; g.fillRect(0, H - 3, W, 3);
      return c;
    }

    if (skinId === 'volcano') {
      const lava = g.createRadialGradient(W / 2, H / 2, 20, W / 2, H / 2, 520);
      lava.addColorStop(0, '#361108'); lava.addColorStop(0.5, '#1e0805'); lava.addColorStop(1, '#120504');
      g.fillStyle = lava; g.fillRect(-BG_PAD, -BG_PAD, W + BG_PAD * 2, H + BG_PAD * 2);
      g.strokeStyle = 'rgba(249, 115, 22, 0.11)'; g.lineWidth = 2;
      g.beginPath(); g.arc(W / 2, H / 2, 84, 0, Math.PI * 2); g.stroke();
      g.strokeStyle = 'rgba(250, 204, 21, 0.08)';
      g.beginPath(); g.arc(W / 2, H / 2, 168, 0, Math.PI * 2); g.stroke();
      g.save(); g.strokeStyle = 'rgba(249, 115, 22, 0.36)'; g.lineWidth = 4; g.setLineDash([20, 14]);
      g.beginPath(); g.moveTo(W / 2, 0); g.lineTo(W / 2, H); g.stroke(); g.restore();
      g.fillStyle = 'rgba(249, 115, 22, 0.5)'; g.fillRect(0, 0, W, 3);
      g.fillStyle = 'rgba(250, 204, 21, 0.45)'; g.fillRect(0, H - 3, W, 3);
      return c;
    }

    if (skinId === 'sakura') {
      const zen = g.createLinearGradient(0, 0, W, H);
      zen.addColorStop(0, '#1e1129'); zen.addColorStop(0.5, '#261433'); zen.addColorStop(1, '#180d22');
      g.fillStyle = zen; g.fillRect(-BG_PAD, -BG_PAD, W + BG_PAD * 2, H + BG_PAD * 2);
      g.fillStyle = 'rgba(249, 168, 212, 0.09)';
      for (let i = 0; i < 24; i++) {
        const px = ((i * 137) % (W - 80)) + 40;
        const py = ((i * 89) % (H - 60)) + 30;
        g.beginPath(); g.ellipse(px, py, 8, 4, (i * 0.7), 0, Math.PI * 2); g.fill();
      }
      g.strokeStyle = 'rgba(249, 168, 212, 0.25)'; g.lineWidth = 2; g.beginPath(); g.arc(W / 2, H / 2, 74, 0, Math.PI * 2); g.stroke();
      g.save(); g.strokeStyle = 'rgba(253, 230, 138, 0.28)'; g.lineWidth = 3; g.setLineDash([12, 16]);
      g.beginPath(); g.moveTo(W / 2, 0); g.lineTo(W / 2, H); g.stroke(); g.restore();
      g.fillStyle = 'rgba(249, 168, 212, 0.48)'; g.fillRect(0, 0, W, 3);
      g.fillStyle = 'rgba(253, 230, 138, 0.48)'; g.fillRect(0, H - 3, W, 3);
      return c;
    }

    if (skinId === 'royal') {
      g.fillStyle = '#0d0b08'; g.fillRect(-BG_PAD, -BG_PAD, W + BG_PAD * 2, H + BG_PAD * 2);
      g.strokeStyle = 'rgba(245, 158, 11, 0.08)'; g.lineWidth = 1;
      g.strokeRect(18, 18, W - 36, H - 36);
      g.strokeRect(26, 26, W - 52, H - 52);
      g.strokeStyle = 'rgba(245, 158, 11, 0.25)'; g.lineWidth = 2;
      g.beginPath(); g.arc(W / 2, H / 2, 76, 0, Math.PI * 2); g.stroke();
      g.beginPath(); g.moveTo(W / 2, H / 2 - 58); g.lineTo(W / 2 + 58, H / 2); g.lineTo(W / 2, H / 2 + 58); g.lineTo(W / 2 - 58, H / 2); g.closePath(); g.stroke();
      g.save(); g.strokeStyle = 'rgba(254, 240, 138, 0.34)'; g.lineWidth = 3; g.setLineDash([18, 14]);
      g.beginPath(); g.moveTo(W / 2, 0); g.lineTo(W / 2, H); g.stroke(); g.restore();
      g.fillStyle = 'rgba(245, 158, 11, 0.55)'; g.fillRect(0, 0, W, 3);
      g.fillStyle = 'rgba(254, 240, 138, 0.5)'; g.fillRect(0, H - 3, W, 3);
      return c;
    }

    // Neón Clásico
    g.fillStyle = '#0b0f19'; g.fillRect(-BG_PAD, -BG_PAD, W + BG_PAD * 2, H + BG_PAD * 2);
    g.strokeStyle = 'rgba(34, 211, 238, 0.04)'; g.lineWidth = 1; g.beginPath();
    for (let x = 0; x <= W; x += 40) { g.moveTo(x + 0.5, 0); g.lineTo(x + 0.5, H); }
    for (let y = 0; y <= H; y += 40) { g.moveTo(0, y + 0.5); g.lineTo(W, y + 0.5); }
    g.stroke();
    g.save(); g.strokeStyle = 'rgba(148, 163, 184, 0.22)'; g.lineWidth = 4; g.setLineDash([18, 16]); g.lineDashOffset = -6;
    g.beginPath(); g.moveTo(W / 2, 0); g.lineTo(W / 2, H); g.stroke(); g.restore();
    g.strokeStyle = 'rgba(148, 163, 184, 0.09)'; g.lineWidth = 2; g.beginPath(); g.arc(W / 2, H / 2, 70, 0, Math.PI * 2); g.stroke();
    g.fillStyle = 'rgba(34, 211, 238, 0.16)'; g.fillRect(0, 0, W, 2);
    g.fillStyle = 'rgba(244, 114, 182, 0.16)'; g.fillRect(0, H - 2, W, 2);
    return c;
  }

  function buildPaddleSprite(color, isFlash, coreColor, pixelated, isRightRetro) {
    const { canvas: c, ctx: g } = createOffscreen(PADDLE_SPRITE_W, PADDLE_SPRITE_H);
    const x = PADDLE_PAD, y = PADDLE_PAD;

    if (pixelated) {
      if (!isFlash) {
        g.fillStyle = '#8bac0f'; g.fillRect(x + 3, y + 3, PADDLE_W, PADDLE_H);
        g.fillStyle = '#0f380f'; g.fillRect(x, y, PADDLE_W, PADDLE_H);
        g.fillStyle = color; g.fillRect(x + 2, y + 2, PADDLE_W - 4, PADDLE_H - 4);
        if (isRightRetro) {
          g.fillStyle = '#8bac0f';
          for (let py = y + 8; py < y + PADDLE_H - 8; py += 12) g.fillRect(x + 4, py, PADDLE_W - 8, 4);
        } else {
          g.fillStyle = '#306230'; g.fillRect(x + 4, y + 6, PADDLE_W - 8, PADDLE_H - 12);
        }
      } else {
        g.fillStyle = coreColor || '#9bbc0f'; g.globalAlpha = 0.85;
        g.fillRect(x - 2, y - 2, PADDLE_W + 4, PADDLE_H + 4);
      }
      g.globalAlpha = 1;
      return c;
    }

    const layers = isFlash
      ? [{ pad: 15, alpha: 0.11, r: 16 }, { pad: 10, alpha: 0.20, r: 13 }, { pad: 5, alpha: 0.35, r: 9 }]
      : [{ pad: 11, alpha: 0.06, r: 14 }, { pad: 7, alpha: 0.13, r: 11 }, { pad: 3.5, alpha: 0.28, r: 8 }];
    g.fillStyle = color;
    for (let i = 0; i < layers.length; i++) {
      const l = layers[i];
      g.globalAlpha = l.alpha;
      drawRoundedRectPath(g, x - l.pad, y - l.pad, PADDLE_W + l.pad * 2, PADDLE_H + l.pad * 2, l.r);
      g.fill();
    }
    if (!isFlash) {
      g.globalAlpha = 1; g.fillStyle = color;
      drawRoundedRectPath(g, x, y, PADDLE_W, PADDLE_H, 6); g.fill();
      g.fillStyle = 'rgba(255, 255, 255, 0.36)';
      drawRoundedRectPath(g, x + 3.5, y + 6, PADDLE_W - 7, PADDLE_H - 12, 3); g.fill();
    } else {
      g.globalAlpha = 0.72; g.fillStyle = coreColor || '#ffffff';
      drawRoundedRectPath(g, x + 2, y + 3, PADDLE_W - 4, PADDLE_H - 6, 4); g.fill();
    }
    g.globalAlpha = 1;
    return c;
  }

  function buildBallSprite(skin) {
    const { canvas: c, ctx: g } = createOffscreen(BALL_SPRITE_SIZE, BALL_SPRITE_SIZE);
    const cx = BALL_SPRITE_HALF, cy = BALL_SPRITE_HALF;
    if (skin.pixelated) {
      g.fillStyle = '#306230'; g.fillRect(cx - BALL_R - 2, cy - BALL_R - 2, (BALL_R + 2) * 2, (BALL_R + 2) * 2);
      g.fillStyle = '#0f380f'; g.fillRect(cx - BALL_R, cy - BALL_R, BALL_R * 2, BALL_R * 2);
      g.fillStyle = '#8bac0f'; g.fillRect(cx - BALL_R + 3, cy - BALL_R + 3, 4, 4);
      return c;
    }
    const grad = g.createRadialGradient(cx, cy, 2, cx, cy, BALL_SPRITE_HALF - 2);
    grad.addColorStop(0.0, '#ffffff'); grad.addColorStop(0.28, skin.ballGlowInner);
    grad.addColorStop(0.45, skin.ballGlowMid); grad.addColorStop(0.72, skin.ballGlowOuter);
    grad.addColorStop(1.0, skin.ballGlowFade);
    g.fillStyle = grad; g.beginPath(); g.arc(cx, cy, BALL_SPRITE_HALF - 2, 0, Math.PI * 2); g.fill();
    g.fillStyle = skin.ballColor; g.beginPath(); g.arc(cx, cy, BALL_R, 0, Math.PI * 2); g.fill();
    return c;
  }

  function buildSmashBallSprite(pixelated) {
    const { canvas: c, ctx: g } = createOffscreen(BALL_SMASH_SPRITE_SIZE, BALL_SMASH_SPRITE_SIZE);
    const cx = BALL_SMASH_SPRITE_HALF, cy = BALL_SMASH_SPRITE_HALF;
    if (pixelated) {
      g.fillStyle = 'rgba(239, 68, 68, 0.35)'; g.fillRect(cx - 15, cy - 15, 30, 30);
      g.fillStyle = '#0f380f'; g.fillRect(cx - 11, cy - 11, 22, 22);
      g.fillStyle = '#ef4444'; g.fillRect(cx - 9, cy - 9, 18, 18);
      g.fillStyle = '#fb923c'; g.fillRect(cx - 6, cy - 6, 12, 12);
      g.fillStyle = '#fef08a'; g.fillRect(cx - 3, cy - 3, 6, 6);
      return c;
    }
    const grad = g.createRadialGradient(cx, cy, 2, cx, cy, BALL_SMASH_SPRITE_HALF - 2);
    grad.addColorStop(0.0, '#fff7ed'); grad.addColorStop(0.24, '#fb923c');
    grad.addColorStop(0.46, 'rgba(239, 68, 68, 0.72)'); grad.addColorStop(0.74, 'rgba(239, 68, 68, 0.24)');
    grad.addColorStop(1.0, 'rgba(239, 68, 68, 0)');
    g.fillStyle = grad; g.beginPath(); g.arc(cx, cy, BALL_SMASH_SPRITE_HALF - 2, 0, Math.PI * 2); g.fill();
    const coreGrad = g.createRadialGradient(cx, cy, 1, cx, cy, BALL_R + 1.5);
    coreGrad.addColorStop(0.0, '#fef08a'); coreGrad.addColorStop(0.55, '#fb923c'); coreGrad.addColorStop(1.0, '#ef4444');
    g.fillStyle = coreGrad; g.beginPath(); g.arc(cx, cy, BALL_R + 1, 0, Math.PI * 2); g.fill();
    return c;
  }

  function buildTrailDotSprite(skin, isSmash) {
    const size = isSmash ? 24 : 20;
    const half = size / 2;
    const { canvas: c, ctx: g } = createOffscreen(size, size);
    if (skin.pixelated) {
      g.fillStyle = isSmash ? '#ef4444' : '#306230';
      const box = isSmash ? 14 : 11;
      g.fillRect(half - box / 2, half - box / 2, box, box);
      return c;
    }
    const grad = g.createRadialGradient(half, half, 1, half, half, half);
    if (isSmash) {
      grad.addColorStop(0.0, 'rgba(253, 186, 116, 0.96)');
      grad.addColorStop(0.45, 'rgba(249, 115, 22, 0.65)');
      grad.addColorStop(0.75, 'rgba(239, 68, 68, 0.35)');
      grad.addColorStop(1.0, 'rgba(239, 68, 68, 0)');
    } else {
      grad.addColorStop(0.0, skin.trailInner); grad.addColorStop(0.55, skin.trailMid); grad.addColorStop(1.0, skin.trailFade);
    }
    g.fillStyle = grad; g.beginPath(); g.arc(half, half, half, 0, Math.PI * 2); g.fill();
    return c;
  }

  function buildCustomTrailSprite(colorInner, colorMid, colorFade, style) {
    const size = 22;
    const half = size / 2;
    const { canvas: c, ctx: g } = createOffscreen(size, size);
    if (style === 'square') {
      g.fillStyle = colorMid; g.fillRect(4, 4, 14, 14);
      g.fillStyle = colorInner; g.fillRect(7, 7, 8, 8);
      return c;
    }
    if (style === 'eclipse') {
      const grad = g.createRadialGradient(half, half, 2, half, half, half);
      grad.addColorStop(0, '#09090b'); grad.addColorStop(0.52, '#f59e0b');
      grad.addColorStop(0.76, 'rgba(254, 240, 138, 0.65)'); grad.addColorStop(1, 'rgba(245, 158, 11, 0)');
      g.fillStyle = grad; g.beginPath(); g.arc(half, half, half, 0, Math.PI * 2); g.fill();
      return c;
    }
    const grad = g.createRadialGradient(half, half, 1, half, half, half);
    grad.addColorStop(0, colorInner); grad.addColorStop(0.55, colorMid); grad.addColorStop(1, colorFade);
    g.fillStyle = grad; g.beginPath(); g.arc(half, half, half, 0, Math.PI * 2); g.fill();
    return c;
  }

  const CUSTOM_TRAIL_SPRITES = {
    gold: buildCustomTrailSprite('rgba(254, 249, 195, 0.98)', 'rgba(250, 204, 21, 0.6)', 'rgba(245, 158, 11, 0)'),
    frost: buildCustomTrailSprite('rgba(255, 255, 255, 0.98)', 'rgba(56, 189, 248, 0.6)', 'rgba(56, 189, 248, 0)'),
    venom: buildCustomTrailSprite('rgba(236, 252, 203, 0.98)', 'rgba(34, 197, 94, 0.62)', 'rgba(34, 197, 94, 0)'),
    plasma: buildCustomTrailSprite('rgba(250, 232, 255, 0.98)', 'rgba(192, 132, 252, 0.62)', 'rgba(244, 114, 182, 0)'),
    pixel: buildCustomTrailSprite('#ffffff', '#38bdf8', 'rgba(56, 189, 248, 0)', 'square'),
    eclipse: buildCustomTrailSprite('', '', '', 'eclipse'),
    prism: [
      buildCustomTrailSprite('rgba(255,255,255,0.9)', 'rgba(34,211,238,0.65)', 'rgba(34,211,238,0)'),
      buildCustomTrailSprite('rgba(255,255,255,0.9)', 'rgba(167,139,250,0.65)', 'rgba(167,139,250,0)'),
      buildCustomTrailSprite('rgba(255,255,255,0.9)', 'rgba(244,114,182,0.65)', 'rgba(244,114,182,0)'),
      buildCustomTrailSprite('rgba(255,255,255,0.9)', 'rgba(250,204,21,0.65)', 'rgba(250,204,21,0)'),
    ],
  };

  function buildCountdownDigitSprite(digit, skin) {
    const { canvas: c, ctx: g } = createOffscreen(COUNTDOWN_SPRITE_SIZE, COUNTDOWN_SPRITE_SIZE);
    const cx = COUNTDOWN_SPRITE_HALF, cy = COUNTDOWN_SPRITE_HALF;
    g.font = skin.pixelated
      ? '900 132px "Courier New", ui-monospace, monospace'
      : '900 132px "Segoe UI", system-ui, Roboto, sans-serif';
    g.textAlign = 'center'; g.textBaseline = 'middle'; g.lineJoin = 'round';
    g.strokeStyle = skin.digitStrokeOuter; g.lineWidth = 20; g.strokeText(digit, cx, cy);
    g.strokeStyle = skin.digitStrokeMid; g.lineWidth = 9; g.strokeText(digit, cx, cy);
    g.fillStyle = skin.digitFill; g.fillText(digit, cx, cy);
    g.strokeStyle = skin.digitStrokeInner; g.lineWidth = 2; g.strokeText(digit, cx, cy);
    return c;
  }

  const skinSpriteCache = {};
  function getSkinSprites(skinId) {
    const id = SKINS[skinId] ? skinId : 'neon';
    if (skinSpriteCache[id]) return skinSpriteCache[id];
    const skin = SKINS[id];
    const bundle = {
      bg: buildBackgroundSprite(id),
      player: buildPaddleSprite(skin.playerColor, false, null, skin.pixelated, false),
      playerFlash: buildPaddleSprite(skin.playerColor, true, skin.pixelated ? '#9bbc0f' : '#ffffff', skin.pixelated, false),
      ai: buildPaddleSprite(skin.aiColor, false, null, skin.pixelated, true),
      aiFlash: buildPaddleSprite(skin.aiColor, true, skin.pixelated ? '#9bbc0f' : '#ffffff', skin.pixelated, true),
      paddleSmash: buildPaddleSprite('#ef4444', true, '#fed7aa', skin.pixelated, false),
      paddleFreeze: buildPaddleSprite('#67e8f9', true, '#e0f2fe', skin.pixelated, false),
      ball: buildBallSprite(skin),
      ballSmash: buildSmashBallSprite(skin.pixelated),
      trailDot: buildTrailDotSprite(skin, false),
      trailDotSmash: buildTrailDotSprite(skin, true),
      digits: {
        1: buildCountdownDigitSprite('1', skin),
        2: buildCountdownDigitSprite('2', skin),
        3: buildCountdownDigitSprite('3', skin),
      },
    };
    skinSpriteCache[id] = bundle;
    return bundle;
  }

  let activeSkinId = 'neon';
  let activeSkin = SKINS.neon;
  let activeSprites = getSkinSprites('neon');

  const TRAIL_ALPHAS = new Float32Array(TRAIL_LENGTH);
  const TRAIL_SIZES = new Float32Array(TRAIL_LENGTH);
  const TRAIL_SMASH_SIZES = new Float32Array(TRAIL_LENGTH);
  const TRAIL_FURIOUS_SIZES = new Float32Array(TRAIL_LENGTH);
  for (let i = 0; i < TRAIL_LENGTH; i++) {
    const k = (i + 1) / TRAIL_LENGTH;
    TRAIL_ALPHAS[i] = k * 0.48;
    TRAIL_SIZES[i] = BALL_R * 2 * (0.45 + k * 0.78);
    TRAIL_SMASH_SIZES[i] = BALL_R * 2 * (0.62 + k * 1.08);
    TRAIL_FURIOUS_SIZES[i] = BALL_R * 2 * (0.85 + k * 1.48);
  }

  // ==========================================================
  //  Audio procedural: SFX + 10 pistas musicales (Web Audio API)
  // ==========================================================
  const MUSIC_TRACKS = {
    neon: {
      bpm: 116, leadType: 'sawtooth', bassType: 'triangle',
      leadFilterHz: 2100, bassFilterHz: 460, leadVol: 0.11, bassVol: 0.22, leadGate: 0.72, bassGate: 0.78,
      lead: [69, 72, 76, 79, 76, 72, 76, 72, 65, 69, 72, 77, 72, 69, 72, 69, 67, 72, 76, 79, 76, 72, 76, 72, 67, 71, 74, 79, 74, 71, 74, 76],
      bass: [45, 0, 45, 0, 45, 0, 45, 48, 41, 0, 41, 0, 41, 0, 41, 45, 48, 0, 48, 0, 48, 0, 48, 43, 43, 0, 43, 0, 43, 0, 47, 43],
    },
    retro89: {
      bpm: 134, leadType: 'square', bassType: 'triangle',
      leadFilterHz: 3400, bassFilterHz: 900, leadVol: 0.095, bassVol: 0.24, leadGate: 0.56, bassGate: 0.68,
      lead: [72, 0, 76, 79, 0, 76, 72, 74, 76, 0, 79, 84, 0, 79, 76, 0, 77, 0, 81, 79, 0, 76, 72, 74, 76, 74, 72, 0, 74, 0, 79, 0],
      bass: [48, 0, 55, 0, 48, 0, 55, 0, 45, 0, 52, 0, 45, 0, 52, 0, 41, 0, 48, 0, 43, 0, 50, 0, 48, 0, 43, 0, 48, 43, 48, 0],
    },
    fireice: {
      bpm: 128, leadType: 'square', bassType: 'sawtooth',
      leadFilterHz: 1850, bassFilterHz: 340, leadVol: 0.09, bassVol: 0.25, leadGate: 0.52, bassGate: 0.62,
      lead: [62, 0, 69, 0, 70, 69, 65, 0, 62, 0, 74, 0, 72, 0, 69, 0, 70, 0, 69, 65, 67, 0, 72, 0, 69, 67, 65, 64, 69, 0, 73, 0],
      bass: [38, 38, 0, 38, 0, 38, 50, 0, 38, 38, 0, 38, 0, 41, 45, 0, 46, 46, 0, 46, 48, 48, 0, 48, 45, 45, 0, 45, 45, 0, 45, 0],
    },
    voltcity: {
      bpm: 142, leadType: 'sawtooth', bassType: 'sawtooth',
      leadFilterHz: 2450, bassFilterHz: 390, leadVol: 0.10, bassVol: 0.24, leadGate: 0.58, bassGate: 0.66,
      lead: [64, 67, 71, 64, 72, 71, 67, 65, 64, 67, 76, 75, 71, 67, 65, 64, 60, 64, 67, 72, 71, 67, 64, 60, 62, 65, 69, 71, 74, 71, 69, 65],
      bass: [40, 40, 52, 40, 40, 40, 52, 41, 40, 40, 52, 40, 43, 40, 41, 40, 36, 36, 48, 36, 36, 36, 48, 36, 38, 38, 50, 38, 43, 41, 40, 39],
    },
    synthsunset: {
      bpm: 108, leadType: 'triangle', bassType: 'sawtooth',
      leadFilterHz: 1900, bassFilterHz: 420, leadVol: 0.14, bassVol: 0.19, leadGate: 0.80, bassGate: 0.78,
      lead: [72, 76, 79, 83, 79, 76, 79, 0, 74, 77, 81, 84, 81, 77, 81, 0, 72, 76, 79, 84, 83, 79, 76, 74, 71, 74, 79, 83, 79, 74, 76, 0],
      bass: [48, 0, 48, 48, 0, 48, 48, 0, 41, 0, 41, 41, 0, 41, 45, 0, 45, 0, 45, 45, 0, 45, 48, 0, 43, 0, 43, 43, 0, 47, 43, 0],
    },
    codegrid: {
      bpm: 132, leadType: 'square', bassType: 'sawtooth',
      leadFilterHz: 1700, bassFilterHz: 360, leadVol: 0.085, bassVol: 0.24, leadGate: 0.48, bassGate: 0.60,
      lead: [64, 0, 67, 64, 71, 0, 67, 64, 74, 0, 71, 67, 64, 67, 71, 0, 62, 0, 66, 62, 69, 0, 66, 62, 71, 0, 69, 66, 64, 0, 67, 0],
      bass: [40, 40, 0, 40, 52, 0, 40, 43, 40, 40, 0, 40, 47, 0, 43, 40, 38, 38, 0, 38, 50, 0, 38, 42, 43, 43, 0, 43, 40, 0, 40, 0],
    },
    abyss: {
      bpm: 102, leadType: 'sine', bassType: 'triangle',
      leadFilterHz: 1600, bassFilterHz: 400, leadVol: 0.16, bassVol: 0.23, leadGate: 0.88, bassGate: 0.85,
      lead: [64, 0, 67, 71, 76, 0, 74, 71, 67, 0, 71, 74, 79, 0, 76, 74, 69, 0, 72, 76, 81, 0, 79, 76, 71, 0, 74, 76, 74, 71, 67, 0],
      bass: [40, 0, 0, 40, 47, 0, 0, 47, 43, 0, 0, 43, 50, 0, 0, 47, 45, 0, 0, 45, 52, 0, 0, 48, 47, 0, 0, 47, 43, 0, 40, 0],
    },
    volcano: {
      bpm: 138, leadType: 'sawtooth', bassType: 'sawtooth',
      leadFilterHz: 1950, bassFilterHz: 320, leadVol: 0.095, bassVol: 0.26, leadGate: 0.46, bassGate: 0.56,
      lead: [62, 62, 65, 69, 0, 68, 65, 62, 74, 0, 73, 69, 65, 69, 68, 65, 62, 65, 68, 69, 74, 0, 77, 74, 73, 69, 68, 65, 62, 0, 65, 68],
      bass: [38, 38, 38, 0, 38, 50, 38, 0, 38, 38, 41, 0, 44, 0, 41, 38, 38, 38, 38, 0, 45, 0, 44, 41, 38, 0, 45, 45, 38, 0, 41, 0],
    },
    sakura: {
      bpm: 112, leadType: 'triangle', bassType: 'sine',
      leadFilterHz: 2300, bassFilterHz: 520, leadVol: 0.15, bassVol: 0.24, leadGate: 0.78, bassGate: 0.80,
      lead: [76, 0, 74, 71, 76, 0, 81, 0, 83, 81, 76, 74, 71, 0, 74, 0, 76, 0, 81, 83, 86, 0, 83, 81, 76, 74, 71, 69, 71, 0, 76, 0],
      bass: [45, 0, 52, 0, 45, 0, 52, 0, 47, 0, 54, 0, 47, 0, 54, 0, 50, 0, 57, 0, 50, 0, 57, 0, 52, 0, 47, 0, 45, 0, 52, 0],
    },
    royal: {
      bpm: 124, leadType: 'sawtooth', bassType: 'triangle',
      leadFilterHz: 2600, bassFilterHz: 540, leadVol: 0.11, bassVol: 0.23, leadGate: 0.66, bassGate: 0.72,
      lead: [69, 73, 76, 81, 0, 76, 73, 76, 74, 78, 81, 86, 0, 81, 78, 74, 76, 80, 83, 88, 0, 83, 80, 76, 81, 76, 73, 69, 76, 0, 81, 0],
      bass: [45, 0, 45, 52, 45, 0, 52, 0, 50, 0, 50, 57, 50, 0, 57, 0, 52, 0, 52, 59, 52, 0, 59, 0, 45, 0, 52, 0, 45, 52, 45, 0],
    },
  };

  function readInitialSfxMuted() {
    const saved = localStorage.getItem(STORAGE_KEYS.sfxMuted);
    if (saved !== null) return saved === '1';
    return localStorage.getItem(STORAGE_KEYS.legacyMuted) === '1';
  }
  function readInitialMusicMuted() {
    const saved = localStorage.getItem(STORAGE_KEYS.musicMuted);
    return saved !== null ? saved === '1' : false;
  }

  const AudioBus = {
    ctx: null, sfxMaster: null, musicMaster: null, leadFilter: null, bassFilter: null,
    sfxVolume: 0.5, musicVolume: 0.34,
    init() {
      if (!this.ctx) {
        const AC = window.AudioContext || window.webkitAudioContext;
        if (!AC) return false;
        this.ctx = new AC();
        this.sfxMaster = this.ctx.createGain();
        this.sfxMaster.gain.value = Sound.muted ? 0 : this.sfxVolume;
        this.sfxMaster.connect(this.ctx.destination);

        this.musicMaster = this.ctx.createGain();
        this.musicMaster.gain.value = Music.muted ? 0 : this.musicVolume;
        this.musicMaster.connect(this.ctx.destination);

        this.leadFilter = this.ctx.createBiquadFilter();
        this.leadFilter.type = 'lowpass';
        this.leadFilter.frequency.value = 2100;
        this.leadFilter.connect(this.musicMaster);

        this.bassFilter = this.ctx.createBiquadFilter();
        this.bassFilter.type = 'lowpass';
        this.bassFilter.frequency.value = 460;
        this.bassFilter.connect(this.musicMaster);
      }
      this.resume();
      return true;
    },
    resume() { if (this.ctx && this.ctx.state === 'suspended') this.ctx.resume().catch(() => {}); },
    suspend() { if (this.ctx && this.ctx.state === 'running') this.ctx.suspend().catch(() => {}); },
  };

  const Sound = {
    muted: readInitialSfxMuted(),
    setMuted(muted) {
      this.muted = !!muted;
      localStorage.setItem(STORAGE_KEYS.sfxMuted, this.muted ? '1' : '0');
      if (AudioBus.sfxMaster && AudioBus.ctx) {
        AudioBus.sfxMaster.gain.setTargetAtTime(this.muted ? 0 : AudioBus.sfxVolume, AudioBus.ctx.currentTime, 0.015);
      }
    },
    tone({ freq, to = null, dur = 0.1, type = 'square', vol = 0.25, delay = 0 }) {
      if (!AudioBus.ctx || !AudioBus.sfxMaster || this.muted || document.hidden) return;
      if (AudioBus.ctx.state === 'suspended') AudioBus.ctx.resume().catch(() => {});
      const t = AudioBus.ctx.currentTime + delay;
      const osc = AudioBus.ctx.createOscillator();
      const gain = AudioBus.ctx.createGain();
      osc.type = type;
      osc.frequency.setValueAtTime(freq, t);
      if (to) osc.frequency.exponentialRampToValueAtTime(to, t + dur);
      gain.gain.setValueAtTime(0.0001, t);
      gain.gain.exponentialRampToValueAtTime(vol, t + 0.006);
      gain.gain.exponentialRampToValueAtTime(0.0001, t + dur);
      osc.connect(gain);
      gain.connect(AudioBus.sfxMaster);
      osc.onended = () => { osc.disconnect(); gain.disconnect(); };
      osc.start(t);
      osc.stop(t + dur + 0.025);
    },
    paddle(speedRatio) {
      const f = 360 + speedRatio * 320;
      this.tone({ freq: f, to: f * 1.6, dur: 0.09, type: 'square', vol: 0.18 });
      this.tone({ freq: f / 2, dur: 0.06, type: 'sine', vol: 0.25 });
    },
    smash() {
      this.tone({ freq: 880, to: 1580, dur: 0.13, type: 'square', vol: 0.18 });
      this.tone({ freq: 520, to: 1080, dur: 0.11, type: 'sawtooth', vol: 0.14 });
      this.tone({ freq: 240, to: 110, dur: 0.09, type: 'triangle', vol: 0.28 });
    },
    powerReady() {
      this.tone({ freq: 784, dur: 0.09, type: 'triangle', vol: 0.22 });
      this.tone({ freq: 1175, dur: 0.16, type: 'sine', vol: 0.22, delay: 0.07 });
    },
    superShot() {
      this.tone({ freq: 145, to: 44, dur: 0.24, type: 'triangle', vol: 0.48 });
      this.tone({ freq: 620, to: 1760, dur: 0.22, type: 'sawtooth', vol: 0.20 });
      this.tone({ freq: 1320, to: 880, dur: 0.18, type: 'square', vol: 0.14, delay: 0.04 });
    },
    orbPickup() {
      this.tone({ freq: 587, to: 1175, dur: 0.12, type: 'sine', vol: 0.25 });
      this.tone({ freq: 880, to: 1397, dur: 0.13, type: 'triangle', vol: 0.18, delay: 0.06 });
    },
    shieldBreak() {
      this.tone({ freq: 920, to: 220, dur: 0.22, type: 'sawtooth', vol: 0.24 });
      this.tone({ freq: 1480, to: 680, dur: 0.16, type: 'triangle', vol: 0.22, delay: 0.03 });
    },
    buy() {
      const notes = [659, 880, 1319];
      for (let i = 0; i < notes.length; i++) this.tone({ freq: notes[i], dur: 0.14, type: 'triangle', vol: 0.24, delay: i * 0.065 });
    },
    levelUp() {
      const notes = [587, 740, 988];
      for (let i = 0; i < notes.length; i++) this.tone({ freq: notes[i], dur: 0.13, type: 'triangle', vol: 0.24, delay: i * 0.07 });
    },
    unlock() {
      const notes = [523, 659, 784, 1047, 1319];
      for (let i = 0; i < notes.length; i++) this.tone({ freq: notes[i], dur: 0.18, type: 'triangle', vol: 0.22, delay: i * 0.08 });
    },
    wall() { this.tone({ freq: 260, to: 170, dur: 0.07, type: 'triangle', vol: 0.32 }); },
    score(playerScored) {
      const notes = playerScored ? [523, 659, 784] : [392, 311, 233];
      for (let i = 0; i < notes.length; i++) this.tone({ freq: notes[i], dur: 0.16, type: 'sawtooth', vol: 0.12, delay: i * 0.1 });
    },
    countdown(final) { this.tone({ freq: final ? 880 : 440, dur: final ? 0.28 : 0.12, type: 'sine', vol: 0.28 }); },
    win() {
      const notes = [523, 659, 784, 1047];
      for (let i = 0; i < notes.length; i++) this.tone({ freq: notes[i], dur: 0.22, type: 'square', vol: 0.12, delay: i * 0.12 });
    },
    lose() {
      const notes = [392, 349, 311, 262];
      for (let i = 0; i < notes.length; i++) this.tone({ freq: notes[i], to: notes[i] * 0.97, dur: 0.28, type: 'triangle', vol: 0.22, delay: i * 0.16 });
    },
    click() { this.tone({ freq: 660, dur: 0.05, type: 'sine', vol: 0.15 }); },
  };

  const Music = {
    muted: readInitialMusicMuted(), trackId: 'neon', running: false, timerId: 0,
    step: 0, nextNoteTime: 0, lookaheadMs: 75, scheduleAheadSec: 0.16,
    setMuted(muted) {
      this.muted = !!muted;
      localStorage.setItem(STORAGE_KEYS.musicMuted, this.muted ? '1' : '0');
      if (AudioBus.musicMaster && AudioBus.ctx) {
        AudioBus.musicMaster.gain.setTargetAtTime(this.muted ? 0 : AudioBus.musicVolume, AudioBus.ctx.currentTime, 0.02);
      }
      if (this.muted) this.stop();
      else this.syncPlayback();
    },
    setTrack(skinId) {
      const nextId = MUSIC_TRACKS[skinId] ? skinId : 'neon';
      if (this.trackId === nextId) return;
      this.trackId = nextId;
      this.step = 0;
      this.applyTrackFilters();
    },
    applyTrackFilters() {
      if (!AudioBus.ctx || !AudioBus.leadFilter || !AudioBus.bassFilter) return;
      const track = MUSIC_TRACKS[this.trackId] || MUSIC_TRACKS.neon;
      const now = AudioBus.ctx.currentTime;
      AudioBus.leadFilter.frequency.setTargetAtTime(track.leadFilterHz, now, 0.04);
      AudioBus.bassFilter.frequency.setTargetAtTime(track.bassFilterHz, now, 0.04);
    },
    scheduleVoice(midi, time, dur, type, vol, dest) {
      if (!midi || !AudioBus.ctx) return;
      const osc = AudioBus.ctx.createOscillator();
      const gain = AudioBus.ctx.createGain();
      osc.type = type;
      osc.frequency.setValueAtTime(midiToFreq(midi), time);
      gain.gain.setValueAtTime(0.0001, time);
      gain.gain.exponentialRampToValueAtTime(vol, time + 0.008);
      gain.gain.exponentialRampToValueAtTime(0.0001, time + dur);
      osc.connect(gain); gain.connect(dest);
      osc.onended = () => { osc.disconnect(); gain.disconnect(); };
      osc.start(time);
      osc.stop(time + dur + 0.02);
    },
    tick() {
      if (!this.running || this.muted || document.hidden || !AudioBus.ctx) return;
      if (AudioBus.ctx.state === 'suspended') return;
      const track = MUSIC_TRACKS[this.trackId] || MUSIC_TRACKS.neon;
      const stepSec = 60 / track.bpm / 4;
      const horizon = AudioBus.ctx.currentTime + this.scheduleAheadSec;
      if (this.nextNoteTime < AudioBus.ctx.currentTime - 0.15) this.nextNoteTime = AudioBus.ctx.currentTime + 0.02;
      let guard = 0;
      while (this.nextNoteTime < horizon && guard < 8) {
        const idx = this.step % track.lead.length;
        if (track.lead[idx]) this.scheduleVoice(track.lead[idx], this.nextNoteTime, stepSec * track.leadGate, track.leadType, track.leadVol, AudioBus.leadFilter);
        if (track.bass[idx]) this.scheduleVoice(track.bass[idx], this.nextNoteTime, stepSec * track.bassGate, track.bassType, track.bassVol, AudioBus.bassFilter);
        this.nextNoteTime += stepSec;
        this.step = (this.step + 1) % track.lead.length;
        guard++;
      }
    },
    start() {
      if (this.running || this.muted || document.hidden) return;
      if (!AudioBus.init()) return;
      this.applyTrackFilters();
      if (AudioBus.musicMaster && AudioBus.ctx) {
        AudioBus.musicMaster.gain.setTargetAtTime(AudioBus.musicVolume, AudioBus.ctx.currentTime, 0.03);
      }
      this.running = true;
      this.nextNoteTime = AudioBus.ctx.currentTime + 0.03;
      this.tick();
      this.timerId = setInterval(() => this.tick(), this.lookaheadMs);
    },
    stop() {
      this.running = false;
      if (this.timerId) { clearInterval(this.timerId); this.timerId = 0; }
      if (AudioBus.musicMaster && AudioBus.ctx) {
        AudioBus.musicMaster.gain.setTargetAtTime(0, AudioBus.ctx.currentTime, 0.02);
      }
    },
    syncPlayback() {
      const shouldPlay = !document.hidden && !this.muted && (game.state === 'playing' || game.state === 'countdown');
      if (shouldPlay) this.start();
      else this.stop();
    },
  };

  function unlockAudio() { AudioBus.init(); Music.syncPlayback(); }
  window.addEventListener('touchstart', unlockAudio, { passive: true, capture: true });
  window.addEventListener('pointerdown', unlockAudio, { passive: true, capture: true });

  // ==========================================================
  //  DOM y resolución adaptativa
  // ==========================================================
  const appEl = document.getElementById('app');
  const stageEl = document.getElementById('stage');
  const canvas = document.getElementById('game');
  const ctx = canvas.getContext('2d', { alpha: false });
  const themeColorMeta = document.querySelector('meta[name="theme-color"]');

  const el = {
    menu: document.getElementById('menu'),
    onboarding: document.getElementById('onboarding'),
    quickplay: document.getElementById('quickplay'),
    setup2p: document.getElementById('setup-2p'),
    setupSurvival: document.getElementById('setup-survival'),
    orbsGuide: document.getElementById('orbs-guide'),
    missions: document.getElementById('missions'),
    skins: document.getElementById('skins'),
    trophies: document.getElementById('trophies'),
    settings: document.getElementById('settings'),
    tournamentScreen: document.getElementById('tournament-screen'),
    pause: document.getElementById('pause'),
    gameover: document.getElementById('gameover'),

    labelLeft: document.getElementById('label-left'),
    labelRight: document.getElementById('label-right'),
    scorePlayer: document.getElementById('score-player'),
    scoreAi: document.getElementById('score-ai'),
    powerP1Wrap: document.getElementById('power-p1-wrap'),
    powerP1Fill: document.getElementById('power-p1-fill'),
    powerP1Text: document.getElementById('power-p1-text'),
    powerP2Wrap: document.getElementById('power-p2-wrap'),
    powerP2Fill: document.getElementById('power-p2-fill'),
    powerP2Text: document.getElementById('power-p2-text'),
    diffLabel: document.getElementById('diff-label'),
    targetLabel: document.getElementById('target-label'),
    footerHint: document.getElementById('footer-hint'),

    profileLevel: document.getElementById('profile-level'),
    profileRank: document.getElementById('profile-rank'),
    profileXpFill: document.getElementById('profile-xp-fill'),
    profileCoins: document.getElementById('profile-coins'),
    profileStreak: document.getElementById('profile-streak'),
    missionsBadge: document.getElementById('missions-badge'),

    trophyToast: document.getElementById('trophy-toast'),
    trophyToastIcon: document.getElementById('trophy-toast-icon'),
    trophyToastKicker: document.getElementById('trophy-toast-kicker'),
    trophyToastTitle: document.getElementById('trophy-toast-title'),

    trophiesCountBadge: document.getElementById('trophies-count-badge'),
    trophiesGrid: document.getElementById('trophies-grid'),
    recTournaments: document.getElementById('rec-tournaments'),
    recStreak: document.getElementById('rec-streak'),
    recRally: document.getElementById('rec-rally'),
    recSupers: document.getElementById('rec-supers'),

    missionsStreakPill: document.getElementById('missions-streak-pill'),
    missionsCoinsPill: document.getElementById('missions-coins-pill'),
    missionsList: document.getElementById('missions-list'),
    missionsBonusText: document.getElementById('missions-bonus-text'),
    missionsClaimBonusBtn: document.getElementById('missions-claim-bonus-btn'),

    orbsGuideGrid: document.getElementById('orbs-guide-grid'),
    tournamentCtaSub: document.getElementById('tournament-cta-sub'),
    menuStatus: document.getElementById('menu-status'),
    quickplaySubtitle: document.getElementById('quickplay-subtitle'),
    setup2pSubtitle: document.getElementById('setup-2p-subtitle'),
    setupSurvivalSubtitle: document.getElementById('setup-survival-subtitle'),

    tabArenas: document.getElementById('tab-arenas'),
    tabTrails: document.getElementById('tab-trails'),
    shopCoinsPill: document.getElementById('shop-coins-pill'),
    skinsGrid: document.getElementById('skins-grid'),
    trailsGrid: document.getElementById('trails-grid'),
    tournamentSkinToggle: document.getElementById('tournament-skin-toggle'),

    setMusicBtn: document.getElementById('set-music-btn'),
    setMusicVal: document.getElementById('set-music-val'),
    setSfxBtn: document.getElementById('set-sfx-btn'),
    setSfxVal: document.getElementById('set-sfx-val'),
    setHapticsBtn: document.getElementById('set-haptics-btn'),
    setHapticsVal: document.getElementById('set-haptics-val'),
    resetProgressBtn: document.getElementById('reset-progress-btn'),

    tournamentStepper: document.getElementById('tournament-stepper'),
    tournamentHeading: document.getElementById('tournament-heading'),
    tournamentUnlockBanner: document.getElementById('tournament-unlock-banner'),
    tournamentStageBadge: document.getElementById('tournament-stage-badge'),
    tournamentArenaName: document.getElementById('tournament-arena-name'),
    tournamentRivalDesc: document.getElementById('tournament-rival-desc'),
    tournamentPlayBtn: document.getElementById('tournament-play-btn'),
    tournamentResetBtn: document.getElementById('tournament-reset-btn'),

    pauseSubtitle: document.getElementById('pause-subtitle'),

    resultTitle: document.getElementById('result-title'),
    resultScore: document.getElementById('result-score'),
    resultRewards: document.getElementById('result-rewards'),
    resultUnlockBanner: document.getElementById('result-unlock-banner'),
    resultDetail: document.getElementById('result-detail'),
    restartBtn: document.getElementById('restart-btn'),
    gameoverExtraBtn: document.getElementById('gameover-extra-btn'),

    musicBtn: document.getElementById('music-btn'),
    sfxBtn: document.getElementById('sfx-btn'),
    pauseBtn: document.getElementById('pause-btn'),
    diffBtns: document.querySelectorAll('.diff-btn'),
    modeOrbsToggles: document.querySelectorAll('.mode-orbs-toggle'),
    orbsInfoBtns: document.querySelectorAll('.orbs-info-btn'),
  };

  let canvasRect = { left: 0, top: 0, width: W, height: H };
  function refreshCanvasRect() {
    const rect = canvas.getBoundingClientRect();
    if (rect.width && rect.height) canvasRect = rect;
    return rect;
  }

  function resizeCanvas() {
    const rect = refreshCanvasRect();
    if (!rect.width || !rect.height) return;
    const dpr = Math.min(window.devicePixelRatio || 1, MAX_DPR);
    const nextW = Math.max(1, Math.min(Math.round(rect.width * dpr), Math.round(W * dpr)));
    const nextH = Math.max(1, Math.min(Math.round(rect.height * dpr), Math.round(H * dpr)));
    if (canvas.width !== nextW || canvas.height !== nextH) { canvas.width = nextW; canvas.height = nextH; }
    ctx.setTransform(canvas.width / W, 0, 0, canvas.height / H, 0, 0);
    if (!loopActive) render();
  }

  // ==========================================================
  //  Persistencia: Ajustes por modo, Skins, Estelas, Perfil, Misiones
  // ==========================================================
  function loadSettings() {
    const def = {
      haptics: true,
      powerUpsByMode: { tournament: true, 'vs-ai': true, '2p': true, survival: false },
    };
    try {
      const p = JSON.parse(localStorage.getItem(STORAGE_KEYS.settings) || 'null');
      if (!p || typeof p !== 'object') return def;
      const legacyGlobal = p.powerUps !== undefined ? !!p.powerUps : true;
      const byMode = (p.powerUpsByMode && typeof p.powerUpsByMode === 'object') ? p.powerUpsByMode : {};
      return {
        haptics: p.haptics !== false,
        powerUpsByMode: {
          tournament: byMode.tournament !== undefined ? !!byMode.tournament : legacyGlobal,
          'vs-ai': byMode['vs-ai'] !== undefined ? !!byMode['vs-ai'] : legacyGlobal,
          '2p': byMode['2p'] !== undefined ? !!byMode['2p'] : legacyGlobal,
          survival: byMode.survival !== undefined ? !!byMode.survival : false,
        },
      };
    } catch (_) { return def; }
  }

  function saveSettings() { localStorage.setItem(STORAGE_KEYS.settings, JSON.stringify(settings)); }

  function areOrbsEnabledForMode(mode) {
    return !!(settings.powerUpsByMode && settings.powerUpsByMode[mode]);
  }

  function loadUnlockedSkins() {
    const set = new Set(['neon']);
    try {
      const parsed = JSON.parse(localStorage.getItem(STORAGE_KEYS.unlockedSkins) || '[]');
      if (Array.isArray(parsed)) {
        for (let i = 0; i < parsed.length; i++) {
          const id = normalizeSkinId(parsed[i]);
          if (id) set.add(id);
        }
      }
    } catch (_) { /* ignorar */ }
    return set;
  }

  function loadUnlockedSet(key, defaults, validator) {
    const set = new Set(defaults);
    try {
      const parsed = JSON.parse(localStorage.getItem(key) || '[]');
      if (Array.isArray(parsed)) {
        for (let i = 0; i < parsed.length; i++) if (validator(parsed[i])) set.add(parsed[i]);
      }
    } catch (_) { /* ignorar */ }
    return set;
  }

  function saveSet(key, set) { localStorage.setItem(key, JSON.stringify(Array.from(set))); }

  function loadTournamentProgress() {
    const fallback = { currentRound: 0, completedRounds: [false, false, false, false], tournamentsWon: 0 };
    try {
      const parsed = JSON.parse(localStorage.getItem(STORAGE_KEYS.tournament) || 'null');
      if (!parsed || typeof parsed !== 'object') return fallback;
      return {
        currentRound: clamp(parseInt(parsed.currentRound, 10) || 0, 0, TOURNAMENT_ROUNDS.length - 1),
        completedRounds: Array.isArray(parsed.completedRounds) && parsed.completedRounds.length === 4
          ? parsed.completedRounds.map(Boolean)
          : [false, false, false, false],
        tournamentsWon: Math.max(0, parseInt(parsed.tournamentsWon, 10) || 0),
      };
    } catch (_) { return fallback; }
  }

  function saveTournamentProgress() { localStorage.setItem(STORAGE_KEYS.tournament, JSON.stringify(tournament)); }

  function loadRecords(savedTournamentsWon) {
    const base = {
      tournamentsWon: Math.max(0, savedTournamentsWon || 0),
      currentWinStreak: 0, bestWinStreak: 0, maxRally: 0,
      totalSuperShots: 0, totalSmashes: 0, totalOrbs: 0,
    };
    try {
      const p = JSON.parse(localStorage.getItem(STORAGE_KEYS.records) || 'null');
      if (!p || typeof p !== 'object') return base;
      return {
        tournamentsWon: Math.max(base.tournamentsWon, parseInt(p.tournamentsWon, 10) || 0),
        currentWinStreak: Math.max(0, parseInt(p.currentWinStreak, 10) || 0),
        bestWinStreak: Math.max(0, parseInt(p.bestWinStreak, 10) || 0),
        maxRally: Math.max(0, parseInt(p.maxRally, 10) || 0),
        totalSuperShots: Math.max(0, parseInt(p.totalSuperShots, 10) || 0),
        totalSmashes: Math.max(0, parseInt(p.totalSmashes, 10) || 0),
        totalOrbs: Math.max(0, parseInt(p.totalOrbs, 10) || 0),
      };
    } catch (_) { return base; }
  }

  function saveRecords() { localStorage.setItem(STORAGE_KEYS.records, JSON.stringify(records)); }

  function loadProfile() {
    const base = { coins: 0, xp: 0, level: 1, dailyStreak: 0, lastCompletedDay: '' };
    try {
      const p = JSON.parse(localStorage.getItem(STORAGE_KEYS.profile) || 'null');
      if (!p || typeof p !== 'object') return base;
      return {
        coins: Math.max(0, parseInt(p.coins, 10) || 0),
        xp: Math.max(0, parseInt(p.xp, 10) || 0),
        level: Math.max(1, parseInt(p.level, 10) || 1),
        dailyStreak: Math.max(0, parseInt(p.dailyStreak, 10) || 0),
        lastCompletedDay: typeof p.lastCompletedDay === 'string' ? p.lastCompletedDay : '',
      };
    } catch (_) { return base; }
  }

  function saveProfile() { localStorage.setItem(STORAGE_KEYS.profile, JSON.stringify(profile)); }

  function generateDailyMissions(dateKey) {
    let seed = hashDateSeed(dateKey);
    const pool = MISSION_POOL.slice();
    const chosen = [];
    const usedMetrics = new Set();
    let tries = 0;
    while (chosen.length < DAILY_MISSION_COUNT && pool.length > 0 && tries++ < 40) {
      seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0;
      const pick = seed % pool.length;
      const tpl = pool[pick];
      if (usedMetrics.has(tpl.metric) && pool.length > DAILY_MISSION_COUNT) continue;
      pool.splice(pick, 1);
      usedMetrics.add(tpl.metric);
      chosen.push({
        id: tpl.id, metric: tpl.metric, title: tpl.title,
        target: tpl.target, reward: tpl.reward, isPeak: !!tpl.isPeak,
        progress: 0, done: false,
      });
    }
    return { date: dateKey, missions: chosen, bonusClaimed: false };
  }

  function loadDailyState() {
    const today = getTodayKey();
    try {
      const parsed = JSON.parse(localStorage.getItem(STORAGE_KEYS.daily) || 'null');
      if (
        parsed &&
        parsed.date === today &&
        Array.isArray(parsed.missions) &&
        parsed.missions.length === DAILY_MISSION_COUNT &&
        parsed.missions.every((m) => typeof m.metric === 'string')
      ) {
        return parsed;
      }
    } catch (_) { /* regenerar */ }
    const fresh = generateDailyMissions(today);
    localStorage.setItem(STORAGE_KEYS.daily, JSON.stringify(fresh));
    return fresh;
  }

  function saveDailyState() { localStorage.setItem(STORAGE_KEYS.daily, JSON.stringify(daily)); }

  function readSavedSurvivalBest() {
    const raw = parseInt(localStorage.getItem(STORAGE_KEYS.survivalBest) || '0', 10);
    return Number.isFinite(raw) && raw > 0 ? raw : 0;
  }

  const settings = loadSettings();
  const unlockedSkins = loadUnlockedSkins();
  const unlockedTrails = loadUnlockedSet(STORAGE_KEYS.unlockedTrails, ['classic'], (id) => !!TRAILS[id]);
  const tournament = loadTournamentProgress();
  const records = loadRecords(tournament.tournamentsWon);
  const unlockedTrophies = loadUnlockedSet(STORAGE_KEYS.trophies, [], (id) => TROPHIES.some((t) => t.id === id));
  const profile = loadProfile();
  let daily = loadDailyState();

  const savedEquipped = normalizeSkinId(localStorage.getItem(STORAGE_KEYS.equippedSkin));
  let equippedSkin = (savedEquipped && unlockedSkins.has(savedEquipped)) ? savedEquipped : 'neon';
  const savedTrail = localStorage.getItem(STORAGE_KEYS.equippedTrail);
  let equippedTrail = (savedTrail && unlockedTrails.has(savedTrail)) ? savedTrail : 'classic';
  let tournamentUseEquippedSkin = localStorage.getItem(STORAGE_KEYS.tournamentUseSkin) === '1';
  let shopTab = 'arenas';
  let orbsGuideReturnState = 'menu';

  // ==========================================================
  //  Notificaciones, Recompensas, Misiones Diarias y Trofeos
  // ==========================================================
  const toastQueue = [];
  let toastTimer = 0;

  function enqueueToast(kicker, title, icon = '★', duration = 2700) {
    toastQueue.push({ kicker, title, icon, duration });
    showNextToast();
  }

  function showNextToast() {
    if (toastTimer || !toastQueue.length || !el.trophyToast) return;
    const item = toastQueue.shift();
    if (el.trophyToastIcon) el.trophyToastIcon.textContent = item.icon;
    if (el.trophyToastKicker) el.trophyToastKicker.textContent = item.kicker;
    if (el.trophyToastTitle) el.trophyToastTitle.textContent = item.title;
    el.trophyToast.classList.add('visible');
    toastTimer = setTimeout(() => {
      el.trophyToast.classList.remove('visible');
      toastTimer = setTimeout(() => { toastTimer = 0; showNextToast(); }, 250);
    }, item.duration);
  }

  function triggerHaptic(ms) {
    if (!settings.haptics) return;
    if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
      try { navigator.vibrate(ms); } catch (_) { /* ignorar */ }
    }
  }

  function grantRewards(coins, xp, trackMatch) {
    if (coins > 0) profile.coins += coins;
    if (xp > 0) profile.xp += xp;
    if (trackMatch) { game.matchCoins += coins; game.matchXp += xp; }

    let levelsGained = 0;
    while (profile.xp >= xpForLevel(profile.level)) {
      profile.xp -= xpForLevel(profile.level);
      profile.level += 1;
      profile.coins += 50; // Premio de +50 monedas en cada subida de nivel
      levelsGained++;
    }
    saveProfile();

    if (levelsGained > 0) {
      Sound.levelUp();
      enqueueToast(
        '¡SUBISTE DE NIVEL!',
        `Nivel ${profile.level} · ${getRankTitle(profile.level)} (+${levelsGained * 50} ◈)`,
        '▲',
        2900
      );
      checkTrophies(true);
    }
  }

  function getDailyChestReward() {
    return Math.min(350, 150 + profile.dailyStreak * 25);
  }

  function advanceDailyMission(metricName, amount) {
    if (daily.date !== getTodayKey()) daily = loadDailyState();
    let changed = false;
    for (let i = 0; i < daily.missions.length; i++) {
      const m = daily.missions[i];
      if (m.metric !== metricName || m.done) continue;
      const next = m.isPeak ? Math.max(m.progress, amount) : m.progress + amount;
      if (next !== m.progress) { m.progress = Math.min(m.target, next); changed = true; }
      if (m.progress >= m.target) {
        m.done = true;
        grantRewards(m.reward, 40, false);
        Sound.unlock();
        enqueueToast('MISIÓN COMPLETADA', `${m.title} (+${m.reward} ◈)`, '✓', 2600);
      }
    }
    if (changed) saveDailyState();
  }

  function claimDailyBonus() {
    if (daily.bonusClaimed) return false;
    if (!daily.missions.every((m) => m.done)) return false;

    daily.bonusClaimed = true;
    saveDailyState();

    const today = getTodayKey();
    if (profile.lastCompletedDay === getYesterdayKey()) profile.dailyStreak += 1;
    else if (profile.lastCompletedDay !== today) profile.dailyStreak = 1;
    profile.lastCompletedDay = today;

    const chestCoins = getDailyChestReward();
    grantRewards(chestCoins, 90, false);
    Sound.buy();
    enqueueToast('COFRE DIARIO ABIERTO', `+${chestCoins} ◈ · Racha: ${profile.dailyStreak}d`, '◈', 3000);
    checkTrophies(true, { dailyComplete: true });
    renderMissionsPanel();
    updateMenuUI();
    return true;
  }

  function unlockTrophy(trophyId, notify) {
    if (unlockedTrophies.has(trophyId)) return false;
    const trophy = TROPHIES.find((t) => t.id === trophyId);
    if (!trophy) return false;
    unlockedTrophies.add(trophyId);
    saveSet(STORAGE_KEYS.trophies, unlockedTrophies);
    if (notify) {
      grantRewards(60, 45, false);
      enqueueToast('TROFEO DESBLOQUEADO', `${trophy.name} (+60 ◈)`, trophy.icon, 2900);
      Sound.unlock();
    }
    return true;
  }

  function checkTrophies(notify, info) {
    let anyNew = false;
    if (records.tournamentsWon >= 1 && unlockTrophy('first_champion', notify)) anyNew = true;
    if (info && info.cleanSheet && unlockTrophy('clean_sheet', notify)) anyNew = true;
    if (records.bestWinStreak >= 5 && unlockTrophy('unstoppable', notify)) anyNew = true;
    if (records.totalSuperShots >= 10 && unlockTrophy('total_fury', notify)) anyNew = true;
    if (records.tournamentsWon >= 3 && unlockTrophy('ping_pong_legend', notify)) anyNew = true;
    if (records.maxRally >= 20 && unlockTrophy('rally_master', notify)) anyNew = true;
    if (records.totalOrbs >= 25 && unlockTrophy('orb_hunter', notify)) anyNew = true;
    if (records.totalSmashes >= 50 && unlockTrophy('smash_king', notify)) anyNew = true;
    if (game.survivalBest >= 25 && unlockTrophy('survivor_pro', notify)) anyNew = true;
    if (profile.level >= 10 && unlockTrophy('high_rank', notify)) anyNew = true;
    if (unlockedSkins.size >= SKIN_ORDER.length && unlockTrophy('collector', notify)) anyNew = true;
    if ((info && info.dailyComplete) || daily.bonusClaimed) {
      if (unlockTrophy('daily_hero', notify)) anyNew = true;
    }
    return anyNew;
  }

  function recordOnePlayerMatchOutcome(playerWon, opponentScore) {
    advanceDailyMission('matches', 1);
    if (playerWon) {
      records.currentWinStreak += 1;
      if (records.currentWinStreak > records.bestWinStreak) records.bestWinStreak = records.currentWinStreak;
      saveRecords();
      advanceDailyMission('wins', 1);
      grantRewards(30, 45, true);
      checkTrophies(true, { cleanSheet: opponentScore === 0 });
    } else {
      records.currentWinStreak = 0;
      saveRecords();
      grantRewards(10, 20, true);
    }
  }

  function unlockSkin(skinId) {
    if (!skinId || !SKINS[skinId] || unlockedSkins.has(skinId)) return false;
    unlockedSkins.add(skinId);
    saveSet(STORAGE_KEYS.unlockedSkins, unlockedSkins);
    checkTrophies(true);
    return true;
  }

  function buyOrEquipSkin(skinId) {
    const skin = SKINS[skinId];
    if (!skin) return false;
    if (unlockedSkins.has(skinId)) {
      equippedSkin = skinId;
      localStorage.setItem(STORAGE_KEYS.equippedSkin, skinId);
      applySkin(skinId);
      renderSkinsGrid();
      updateMenuUI();
      Sound.click();
      return true;
    }
    if (skin.price > 0 && profile.coins >= skin.price) {
      profile.coins -= skin.price;
      saveProfile();
      unlockSkin(skinId);
      equippedSkin = skinId;
      localStorage.setItem(STORAGE_KEYS.equippedSkin, skinId);
      applySkin(skinId);
      Sound.buy();
      enqueueToast('ARENA DESBLOQUEADA', skin.name, '◈', 2500);
      renderSkinsGrid();
      updateMenuUI();
      return true;
    }
    Sound.wall();
    return false;
  }

  function buyOrEquipTrail(trailId) {
    const tr = TRAILS[trailId];
    if (!tr) return false;
    if (unlockedTrails.has(trailId)) {
      equippedTrail = trailId;
      localStorage.setItem(STORAGE_KEYS.equippedTrail, trailId);
      renderTrailsGrid();
      Sound.click();
      return true;
    }
    if (tr.price > 0 && profile.coins >= tr.price) {
      profile.coins -= tr.price;
      saveProfile();
      unlockedTrails.add(trailId);
      saveSet(STORAGE_KEYS.unlockedTrails, unlockedTrails);
      equippedTrail = trailId;
      localStorage.setItem(STORAGE_KEYS.equippedTrail, trailId);
      Sound.buy();
      enqueueToast('ESTELA DESBLOQUEADA', tr.name, '★', 2500);
      renderTrailsGrid();
      updateMenuUI();
      return true;
    }
    Sound.wall();
    return false;
  }

  function applySkin(skinId) {
    const id = SKINS[skinId] ? skinId : 'neon';
    activeSkinId = id;
    activeSkin = SKINS[id];
    activeSprites = getSkinSprites(id);
    if (document.body) document.body.dataset.theme = id;
    if (themeColorMeta) themeColorMeta.setAttribute('content', activeSkin.themeColor);
    Music.setTrack(id);
    if (!loopActive) render();
  }

  function getTournamentRoundSkin(roundIdx) {
    if (tournamentUseEquippedSkin && unlockedSkins.has(equippedSkin)) return equippedSkin;
    return TOURNAMENT_ROUNDS[clamp(roundIdx, 0, TOURNAMENT_ROUNDS.length - 1)].skin;
  }

  // ==========================================================
  //  Estado del juego y pools pre-asignados (cero GC en juego)
  // ==========================================================
  const player = {
    baseX: PADDLE_MARGIN, prevX: PADDLE_MARGIN, x: PADDLE_MARGIN,
    y: H / 2 - PADDLE_H / 2, w: PADDLE_W, h: PADDLE_H,
    vy: 0, flash: 0, lunge: 0, lungeTarget: 0,
    smashForwardTimer: 0, smashSwipeTimer: 0, smashSwipeDir: 0, smashFlash: 0,
    power: 0, sizeTimer: 0, freezeTimer: 0, shield: false,
  };

  const ai = {
    baseX: W - PADDLE_MARGIN - PADDLE_W, prevX: W - PADDLE_MARGIN - PADDLE_W, x: W - PADDLE_MARGIN - PADDLE_W,
    y: H / 2 - PADDLE_H / 2, w: PADDLE_W, h: PADDLE_H,
    vy: 0, flash: 0, lunge: 0, lungeTarget: 0,
    smashForwardTimer: 0, smashSwipeTimer: 0, smashSwipeDir: 0, smashFlash: 0,
    power: 0, sizeTimer: 0, freezeTimer: 0, shield: false,
    target: H / 2, reactTimer: 0, thinkTimer: 0, errorOffset: 0, lastDir: 0, aimDir: 1,
  };

  const ball = {
    x: W / 2, y: H / 2, vx: 0, vy: 0,
    speed: BALL_START_SPEED, baseSpeed: BALL_START_SPEED,
    isSmash: false, isFurious: false, curve: 0, emberTimer: 0,
    lastHitBy: null,
  };

  const orb = {
    active: false, type: 'big', symbol: '+', color: '#22c55e', label: '',
    x: W / 2, y: H / 2, r: ORB_RADIUS, pulse: 0, spawnTimer: 7.0,
  };

  const trailX = new Float32Array(TRAIL_LENGTH);
  const trailY = new Float32Array(TRAIL_LENGTH);
  const trailSmash = new Uint8Array(TRAIL_LENGTH);
  let trailHead = 0, trailCount = 0;
  function clearTrail() { trailHead = 0; trailCount = 0; }
  function pushTrail(x, y, stateCode) {
    trailX[trailHead] = x; trailY[trailHead] = y; trailSmash[trailHead] = stateCode;
    trailHead = (trailHead + 1) % TRAIL_LENGTH;
    if (trailCount < TRAIL_LENGTH) trailCount++;
  }

  const pX = new Float32Array(MAX_PARTICLES);
  const pY = new Float32Array(MAX_PARTICLES);
  const pVx = new Float32Array(MAX_PARTICLES);
  const pVy = new Float32Array(MAX_PARTICLES);
  const pLife = new Float32Array(MAX_PARTICLES);
  const pInvMax = new Float32Array(MAX_PARTICLES);
  const pSize = new Float32Array(MAX_PARTICLES);
  const pColor = new Uint8Array(MAX_PARTICLES);
  let particleCount = 0;
  function clearParticles() { particleCount = 0; }

  const rings = [];
  for (let i = 0; i < MAX_RINGS; i++) rings.push({ active: false, x: 0, y: 0, r: 8, maxR: 54, life: 0, maxLife: 0.3, color: '#22d3ee' });
  let nextRingSlot = 0;
  function clearRings() { for (let i = 0; i < MAX_RINGS; i++) rings[i].active = false; }
  function spawnRing(x, y, maxR, color, duration = 0.28) {
    let slot = null;
    for (let i = 0; i < MAX_RINGS; i++) { if (!rings[i].active) { slot = rings[i]; break; } }
    if (!slot) { slot = rings[nextRingSlot]; nextRingSlot = (nextRingSlot + 1) % MAX_RINGS; }
    slot.active = true; slot.x = x; slot.y = y; slot.r = 8; slot.maxR = maxR;
    slot.life = duration; slot.maxLife = duration; slot.color = color;
  }
  function updateRings(dt) {
    for (let i = 0; i < MAX_RINGS; i++) {
      const r = rings[i];
      if (!r.active) continue;
      r.life -= dt;
      if (r.life <= 0) r.active = false;
      else r.r = 8 + (r.maxR - 8) * (1 - r.life / r.maxLife);
    }
  }

  const callouts = [];
  for (let i = 0; i < MAX_CALLOUTS; i++) callouts.push({ active: false, text: '', x: 0, y: 0, color: '#fb923c', life: 0, maxLife: 0.75 });
  let nextCalloutSlot = 0;
  function clearCallouts() { for (let i = 0; i < MAX_CALLOUTS; i++) callouts[i].active = false; }
  function spawnCallout(text, x, y, color, duration = 0.75) {
    let slot = null;
    for (let i = 0; i < MAX_CALLOUTS; i++) { if (!callouts[i].active) { slot = callouts[i]; break; } }
    if (!slot) { slot = callouts[nextCalloutSlot]; nextCalloutSlot = (nextCalloutSlot + 1) % MAX_CALLOUTS; }
    slot.active = true; slot.text = text; slot.x = x; slot.y = y;
    slot.color = color; slot.life = duration; slot.maxLife = duration;
  }
  function updateCallouts(dt) {
    for (let i = 0; i < MAX_CALLOUTS; i++) {
      const c = callouts[i];
      if (!c.active) continue;
      c.life -= dt; c.y -= dt * 24;
      if (c.life <= 0) c.active = false;
    }
  }

  const survivalAICfg = {
    maxSpeed: 340, accel: 2200, reaction: 0.22, error: 32,
    edgeAim: 0.25, wallAnticipation: 0.85, mistakeChance: 0.03,
  };
  function getSurvivalAIConfig(level) {
    const lvl = Math.max(0, level - 1);
    survivalAICfg.maxSpeed = Math.min(960, 340 + lvl * 55);
    survivalAICfg.accel = Math.min(6800, 2200 + lvl * 380);
    survivalAICfg.reaction = Math.max(0.03, 0.22 - lvl * 0.022);
    survivalAICfg.error = Math.max(4, 32 - lvl * 3);
    survivalAICfg.edgeAim = Math.min(0.85, 0.2 + lvl * 0.08);
    survivalAICfg.wallAnticipation = Math.min(1.0, 0.7 + lvl * 0.06);
    return survivalAICfg;
  }

  const game = {
    state: 'menu',
    pausedFrom: null,
    mode: MODES.TOURNAMENT,
    difficulty: 'normal',
    scores: { player: 0, ai: 0 },
    winScore: TOURNAMENT_WIN_SCORE,
    survivalHits: 0,
    survivalLevel: 1,
    survivalBest: readSavedSurvivalBest(),
    survivalNewRecord: false,
    countdown: 0,
    lastCountShown: 0,
    serveDir: 1,
    rally: 0,
    shake: 0,
    hitStop: 0,
    matchCoins: 0,
    matchXp: 0,
    lastUnlockedSkin: null,
    tournamentChampionRun: false,
  };

  let rafId = 0, loopActive = false, lastRenderTime = 0, lastUpdateTime = 0;
  let gameoverSoundTimer = 0, lastTouchTimestamp = 0, lastBackPressMs = -9999;
  let resetConfirmArmed = false;

  function createControlState() {
    return {
      up: false, down: false, pointerActive: false, pointerY: H / 2,
      touchId: null, lastX: 0, lastY: 0, lastTime: 0, anchorX: 0,
      swipeDistY: 0, swipeSignY: 0, smoothVy: 0, smoothVxForward: 0,
    };
  }
  const controls = [createControlState(), createControlState()];
  const fieldPoint = { x: 0, y: H / 2 };

  function resetControlState(ctrl) {
    ctrl.up = false; ctrl.down = false; ctrl.pointerActive = false; ctrl.pointerY = H / 2;
    ctrl.touchId = null; ctrl.lastX = 0; ctrl.lastY = 0; ctrl.lastTime = 0;
    ctrl.anchorX = 0; ctrl.swipeDistY = 0; ctrl.swipeSignY = 0;
    ctrl.smoothVy = 0; ctrl.smoothVxForward = 0;
  }
  function clearActiveTouches() {
    for (let s = 0; s < 2; s++) {
      controls[s].touchId = null; controls[s].smoothVy = 0;
      controls[s].smoothVxForward = 0; controls[s].swipeDistY = 0; controls[s].swipeSignY = 0;
    }
  }

  // ==========================================================
  //  Control del bucle (60 FPS + ahorro total en reposo)
  // ==========================================================
  function shouldRunLoop() { return !document.hidden && (game.state === 'playing' || game.state === 'countdown'); }
  function startLoop() {
    Music.syncPlayback();
    if (loopActive || !shouldRunLoop()) return;
    loopActive = true;
    const now = performance.now();
    lastRenderTime = now - FRAME_INTERVAL;
    lastUpdateTime = now;
    rafId = requestAnimationFrame(frame);
  }
  function stopLoop() {
    loopActive = false;
    if (rafId) { cancelAnimationFrame(rafId); rafId = 0; }
    Music.syncPlayback();
  }
  function renderStatic() { stopLoop(); render(); }

  // ==========================================================
  //  UI de Overlays, Barras de Poder alineadas, Guía de Orbes, Tienda
  // ==========================================================
  function updatePauseBtn() {
    const show = game.state === 'playing' || game.state === 'countdown' || game.state === 'paused';
    el.pauseBtn.classList.toggle('hidden', !show);
  }

  function updatePowerBars() {
    const activeMatch = game.state === 'playing' || game.state === 'countdown' || game.state === 'paused';
    const showP2 = activeMatch && game.mode === MODES.TWO_P;

    if (el.powerP1Wrap) {
      el.powerP1Wrap.classList.toggle('hidden', !activeMatch);
      el.powerP1Wrap.classList.remove('invisible');
      const p1Pct = clamp(Math.round(player.power), 0, 100);
      el.powerP1Fill.style.width = `${p1Pct}%`;
      el.powerP1Text.textContent = p1Pct >= 100 ? 'MAX' : `${p1Pct}%`;
      el.powerP1Wrap.classList.toggle('ready', p1Pct >= 100);
    }

    if (el.powerP2Wrap) {
      // En modo 1J mantenemos el hueco invisible para que TÚ y IA queden perfectamente alineados
      el.powerP2Wrap.classList.toggle('hidden', !activeMatch);
      el.powerP2Wrap.classList.toggle('invisible', activeMatch && !showP2);
      const p2Pct = clamp(Math.round(ai.power), 0, 100);
      el.powerP2Fill.style.width = `${p2Pct}%`;
      el.powerP2Text.textContent = p2Pct >= 100 ? 'MAX' : `${p2Pct}%`;
      el.powerP2Wrap.classList.toggle('ready', p2Pct >= 100);
    }
  }

  function syncModeOrbsToggles() {
    el.modeOrbsToggles.forEach((btn) => {
      const m = btn.dataset.orbsMode;
      const enabled = areOrbsEnabledForMode(m);
      btn.setAttribute('aria-pressed', String(enabled));
      btn.textContent = enabled ? 'Orbes de Poder: ACTIVADOS' : 'Orbes de Poder: DESACTIVADOS';
    });
  }

  function setOverlay(name) {
    el.menu.classList.toggle('visible', name === 'menu');
    if (el.onboarding) el.onboarding.classList.toggle('visible', name === 'onboarding');
    el.quickplay.classList.toggle('visible', name === 'quickplay');
    if (el.setup2p) el.setup2p.classList.toggle('visible', name === 'setup-2p');
    if (el.setupSurvival) el.setupSurvival.classList.toggle('visible', name === 'setup-survival');
    if (el.orbsGuide) el.orbsGuide.classList.toggle('visible', name === 'orbs-guide');
    if (el.missions) el.missions.classList.toggle('visible', name === 'missions');
    el.skins.classList.toggle('visible', name === 'skins');
    if (el.trophies) el.trophies.classList.toggle('visible', name === 'trophies');
    if (el.settings) el.settings.classList.toggle('visible', name === 'settings');
    el.tournamentScreen.classList.toggle('visible', name === 'intermission');
    el.pause.classList.toggle('visible', name === 'pause');
    el.gameover.classList.toggle('visible', name === 'gameover');
    updatePauseBtn();
    updatePowerBars();
  }

  function bumpElement(node) {
    node.classList.remove('bump');
    void node.offsetWidth;
    node.classList.add('bump');
  }

  function updateHudLabels() {
    el.targetLabel.classList.remove('level-up');
    el.scoreAi.classList.remove('record-live');

    if (game.mode === MODES.TOURNAMENT) {
      const round = TOURNAMENT_ROUNDS[tournament.currentRound] || TOURNAMENT_ROUNDS[0];
      el.labelLeft.textContent = 'TÚ'; el.labelRight.textContent = 'IA';
      el.diffLabel.textContent = `R${round.index + 1}/4 · ${round.shortName.toUpperCase()}`;
      el.targetLabel.textContent = `${activeSkin.arenaTitle.toUpperCase()} · A ${TOURNAMENT_WIN_SCORE}`;
      el.footerHint.textContent = `Torneo R${round.index + 1}: ${round.rivalName} · 3 Smash = Pelota Furiosa`;
    } else if (game.mode === MODES.TWO_P) {
      el.labelLeft.textContent = 'J1'; el.labelRight.textContent = 'J2';
      el.diffLabel.textContent = '2 JUGADORES';
      el.targetLabel.textContent = `PRIMERO A ${QUICK_WIN_SCORE}`;
      el.footerHint.textContent = 'Mitad izq: J1 · Mitad der: J2 (multitáctil) · 3 Smash = Pelota Furiosa';
    } else if (game.mode === MODES.SURVIVAL) {
      el.labelLeft.textContent = 'RACHA'; el.labelRight.textContent = 'RÉCORD';
      el.diffLabel.textContent = 'SUPERVIVENCIA';
      el.targetLabel.textContent = `IA NV. ${game.survivalLevel}`;
      if (game.survivalLevel > 1) el.targetLabel.classList.add('level-up');
      if (game.survivalNewRecord) el.scoreAi.classList.add('record-live');
      el.footerHint.textContent = 'Cada 5 golpes la IA acelera · 3 Smash = Pelota Furiosa';
    } else {
      el.labelLeft.textContent = 'TÚ'; el.labelRight.textContent = 'IA';
      el.diffLabel.textContent = DIFFICULTY[game.difficulty].label;
      el.targetLabel.textContent = `PRIMERO A ${QUICK_WIN_SCORE}`;
      el.footerHint.textContent = 'Arrastrá para mover · 3 Smash = Pelota Furiosa';
    }
  }

  function updateScoreboard(bumpWho) {
    if (game.mode === MODES.SURVIVAL) {
      el.scorePlayer.textContent = game.survivalHits;
      el.scoreAi.textContent = game.survivalBest;
      el.scoreAi.classList.toggle('record-live', game.survivalNewRecord);
      if (bumpWho === 'player' || bumpWho === 'both') bumpElement(el.scorePlayer);
      if (bumpWho === 'ai' || bumpWho === 'both') bumpElement(el.scoreAi);
    } else {
      el.scorePlayer.textContent = game.scores.player;
      el.scoreAi.textContent = game.scores.ai;
      if (bumpWho) bumpElement(bumpWho === 'player' ? el.scorePlayer : el.scoreAi);
    }
  }

  function updateMenuUI() {
    if (daily.date !== getTodayKey()) daily = loadDailyState();

    if (el.profileLevel) el.profileLevel.textContent = `NV. ${profile.level}`;
    if (el.profileRank) el.profileRank.textContent = getRankTitle(profile.level);
    if (el.profileXpFill) {
      const pct = clamp(Math.round((profile.xp / xpForLevel(profile.level)) * 100), 0, 100);
      el.profileXpFill.style.width = `${pct}%`;
    }
    if (el.profileCoins) el.profileCoins.textContent = `${profile.coins} ◈`;
    if (el.profileStreak) {
      el.profileStreak.textContent = `🔥 ${profile.dailyStreak}d`;
      el.profileStreak.classList.toggle('hidden', profile.dailyStreak <= 0);
    }

    const doneCount = daily.missions.filter((m) => m.done).length;
    if (el.missionsBadge) {
      el.missionsBadge.textContent = (doneCount === DAILY_MISSION_COUNT && !daily.bonusClaimed)
        ? '★'
        : `${doneCount}/${DAILY_MISSION_COUNT}`;
    }

    const round = TOURNAMENT_ROUNDS[tournament.currentRound] || TOURNAMENT_ROUNDS[0];
    if (tournament.currentRound > 0) {
      el.tournamentCtaSub.textContent = `Continuar · Ronda ${round.index + 1}/4 (${round.shortName})`;
    } else if (tournament.tournamentsWon > 0) {
      const titles = tournament.tournamentsWon === 1 ? '1 título' : `${tournament.tournamentsWon} títulos`;
      el.tournamentCtaSub.textContent = `4 Rondas · ${titles} · Desbloqueá Canchas`;
    } else {
      el.tournamentCtaSub.textContent = '4 Rondas · Desbloqueá Canchas';
    }

    const skinObj = SKINS[equippedSkin] || SKINS.neon;
    const recordText = game.survivalBest > 0 ? ` · Sup.: ${game.survivalBest}` : '';
    el.menuStatus.textContent =
      `Arena: ${skinObj.name} · Skins: ${unlockedSkins.size}/${SKIN_ORDER.length} · Trofeos: ${unlockedTrophies.size}/${TROPHIES.length}${recordText}`;
    el.quickplaySubtitle.textContent = `Primero a ${QUICK_WIN_SCORE} puntos · Arena: ${skinObj.name}`;
    if (el.setup2pSubtitle) {
      el.setup2pSubtitle.textContent = `Multitáctil · Izq: J1 / Der: J2 · Arena: ${skinObj.name} · Primero a ${QUICK_WIN_SCORE}`;
    }
    if (el.setupSurvivalSubtitle) {
      const unit = game.survivalBest === 1 ? 'golpe' : 'golpes';
      el.setupSurvivalSubtitle.textContent = `La IA acelera cada ${SURVIVAL_HITS_PER_LEVEL} golpes · Récord actual: ${game.survivalBest} ${unit}`;
    }

    syncModeOrbsToggles();
    updateHudLabels();
    updateScoreboard();
  }

  function renderOrbsGuide() {
    if (!el.orbsGuideGrid) return;
    el.orbsGuideGrid.innerHTML = '';
    for (let i = 0; i < ORB_TYPES.length; i++) {
      const o = ORB_TYPES[i];
      const card = document.createElement('div');
      card.className = 'orb-guide-card';
      card.setAttribute('role', 'listitem');

      const swatch = document.createElement('span');
      swatch.className = 'orb-swatch';
      swatch.style.background = o.color;
      swatch.textContent = o.symbol;

      const info = document.createElement('div');
      info.className = 'orb-guide-info';

      const nameEl = document.createElement('span');
      nameEl.className = 'orb-guide-name';
      nameEl.textContent = o.name;

      const descEl = document.createElement('p');
      descEl.className = 'orb-guide-desc';
      descEl.textContent = o.desc;

      info.appendChild(nameEl);
      info.appendChild(descEl);
      card.appendChild(swatch);
      card.appendChild(info);
      el.orbsGuideGrid.appendChild(card);
    }
  }

  function renderSkinsGrid() {
    if (!el.skinsGrid) return;
    el.skinsGrid.innerHTML = '';
    if (el.shopCoinsPill) el.shopCoinsPill.textContent = `${profile.coins} ◈`;

    el.tournamentSkinToggle.setAttribute('aria-pressed', String(tournamentUseEquippedSkin));
    el.tournamentSkinToggle.textContent = tournamentUseEquippedSkin ? 'Torneo: Equipada' : 'Torneo: Alternadas';

    for (let i = 0; i < SKIN_ORDER.length; i++) {
      const id = SKIN_ORDER[i];
      const skin = SKINS[id];
      const isUnlocked = unlockedSkins.has(id);
      const isEquipped = equippedSkin === id;
      const canBuy = !isUnlocked && skin.price > 0 && profile.coins >= skin.price;

      const card = document.createElement('button');
      card.type = 'button';
      card.dataset.skin = id;
      card.className = 'skin-card' + (isEquipped ? ' equipped' : '') + (canBuy ? ' buyable' : isUnlocked ? '' : ' locked');
      card.setAttribute('role', 'listitem');

      const preview = document.createElement('div');
      preview.className = 'skin-preview';
      preview.style.background = skin.previewBg;
      const leftBar = document.createElement('span'); leftBar.className = 'mini-paddle'; leftBar.style.background = skin.playerColor;
      const miniBall = document.createElement('span'); miniBall.className = 'mini-ball'; miniBall.style.background = skin.ballColor;
      if (skin.pixelated) miniBall.style.borderRadius = '0';
      const rightBar = document.createElement('span'); rightBar.className = 'mini-paddle'; rightBar.style.background = skin.aiColor;
      preview.appendChild(leftBar); preview.appendChild(miniBall); preview.appendChild(rightBar);

      const head = document.createElement('div'); head.className = 'skin-card-head';
      const nameEl = document.createElement('span'); nameEl.className = 'skin-name'; nameEl.textContent = skin.name;
      const tagEl = document.createElement('span');
      if (isEquipped) { tagEl.className = 'skin-tag equipped'; tagEl.textContent = 'EQUIPADA'; }
      else if (isUnlocked) { tagEl.className = 'skin-tag unlocked'; tagEl.textContent = 'EQUIPAR'; }
      else if (skin.price > 0) { tagEl.className = 'skin-tag ' + (canBuy ? 'buyable' : 'locked'); tagEl.textContent = `${skin.price} ◈`; }
      else { tagEl.className = 'skin-tag locked'; tagEl.textContent = 'TORNEO'; }
      head.appendChild(nameEl); head.appendChild(tagEl);

      const desc = document.createElement('p'); desc.className = 'skin-desc';
      desc.textContent = isUnlocked ? skin.styleDesc : skin.unlockHint;

      card.appendChild(preview); card.appendChild(head); card.appendChild(desc);
      card.addEventListener('click', () => { unlockAudio(); buyOrEquipSkin(id); });
      el.skinsGrid.appendChild(card);
    }
  }

  function renderTrailsGrid() {
    if (!el.trailsGrid) return;
    el.trailsGrid.innerHTML = '';
    if (el.shopCoinsPill) el.shopCoinsPill.textContent = `${profile.coins} ◈`;

    for (let i = 0; i < TRAIL_ORDER.length; i++) {
      const id = TRAIL_ORDER[i];
      const tr = TRAILS[id];
      const isUnlocked = unlockedTrails.has(id);
      const isEquipped = equippedTrail === id;
      const canBuy = !isUnlocked && profile.coins >= tr.price;

      const card = document.createElement('button');
      card.type = 'button';
      card.dataset.trail = id;
      card.className = 'skin-card' + (isEquipped ? ' equipped' : '') + (canBuy ? ' buyable' : isUnlocked ? '' : ' locked');
      card.setAttribute('role', 'listitem');

      const preview = document.createElement('div'); preview.className = 'skin-preview'; preview.style.background = tr.previewBg;
      const head = document.createElement('div'); head.className = 'skin-card-head';
      const nameEl = document.createElement('span'); nameEl.className = 'skin-name'; nameEl.textContent = tr.name;
      const tagEl = document.createElement('span');
      if (isEquipped) { tagEl.className = 'skin-tag equipped'; tagEl.textContent = 'EQUIPADA'; }
      else if (isUnlocked) { tagEl.className = 'skin-tag unlocked'; tagEl.textContent = 'EQUIPAR'; }
      else { tagEl.className = 'skin-tag ' + (canBuy ? 'buyable' : 'locked'); tagEl.textContent = `${tr.price} ◈`; }
      head.appendChild(nameEl); head.appendChild(tagEl);

      const desc = document.createElement('p'); desc.className = 'skin-desc'; desc.textContent = tr.desc;
      card.appendChild(preview); card.appendChild(head); card.appendChild(desc);
      card.addEventListener('click', () => { unlockAudio(); buyOrEquipTrail(id); });
      el.trailsGrid.appendChild(card);
    }
  }

  function setShopTab(tab) {
    shopTab = tab === 'trails' ? 'trails' : 'arenas';
    if (el.tabArenas) { el.tabArenas.classList.toggle('selected', shopTab === 'arenas'); el.tabArenas.setAttribute('aria-selected', String(shopTab === 'arenas')); }
    if (el.tabTrails) { el.tabTrails.classList.toggle('selected', shopTab === 'trails'); el.tabTrails.setAttribute('aria-selected', String(shopTab === 'trails')); }
    if (el.skinsGrid) el.skinsGrid.classList.toggle('hidden', shopTab !== 'arenas');
    if (el.trailsGrid) el.trailsGrid.classList.toggle('hidden', shopTab !== 'trails');
    if (shopTab === 'arenas') renderSkinsGrid();
    else renderTrailsGrid();
  }

  function renderMissionsPanel() {
    if (daily.date !== getTodayKey()) daily = loadDailyState();
    if (el.missionsStreakPill) el.missionsStreakPill.textContent = `RACHA: ${profile.dailyStreak} DÍAS`;
    if (el.missionsCoinsPill) el.missionsCoinsPill.textContent = `${profile.coins} ◈`;
    if (!el.missionsList) return;
    el.missionsList.innerHTML = '';

    let completed = 0;
    for (let i = 0; i < daily.missions.length; i++) {
      const m = daily.missions[i];
      if (m.done) completed++;
      const card = document.createElement('div');
      card.className = 'mission-card' + (m.done ? ' done' : '');
      card.setAttribute('role', 'listitem');

      const main = document.createElement('div'); main.className = 'mission-main';
      const title = document.createElement('div'); title.className = 'mission-title'; title.textContent = m.title;
      const barWrap = document.createElement('div'); barWrap.className = 'mission-bar-wrap';
      const bar = document.createElement('div'); bar.className = 'mission-bar';
      const fill = document.createElement('div'); fill.className = 'mission-bar-fill';
      fill.style.width = `${Math.min(100, Math.round((m.progress / m.target) * 100))}%`;
      bar.appendChild(fill);
      const prog = document.createElement('span'); prog.className = 'mission-prog'; prog.textContent = `${m.progress}/${m.target}`;
      barWrap.appendChild(bar); barWrap.appendChild(prog);
      main.appendChild(title); main.appendChild(barWrap);

      const reward = document.createElement('span'); reward.className = 'mission-reward';
      reward.textContent = m.done ? '✓' : `+${m.reward} ◈`;
      card.appendChild(main); card.appendChild(reward);
      el.missionsList.appendChild(card);
    }

    const allDone = completed === daily.missions.length;
    const chestCoins = getDailyChestReward();
    if (el.missionsClaimBonusBtn) {
      el.missionsClaimBonusBtn.textContent = `COBRAR +${chestCoins} ◈`;
      el.missionsClaimBonusBtn.classList.toggle('hidden', !(allDone && !daily.bonusClaimed));
    }
    if (el.missionsBonusText) {
      if (daily.bonusClaimed) {
        el.missionsBonusText.textContent = '✓ ¡Cofre Diario cobrado! Volvé mañana para subir tu racha.';
      } else if (allDone) {
        el.missionsBonusText.textContent = '¡Todas completas! Abrí tu Cofre Diario:';
      } else {
        el.missionsBonusText.textContent = `Completá las ${DAILY_MISSION_COUNT} misiones (${completed}/${DAILY_MISSION_COUNT}) para el Cofre (+${chestCoins} ◈)`;
      }
    }
  }

  function renderTrophiesPanel() {
    if (el.recTournaments) el.recTournaments.textContent = records.tournamentsWon;
    if (el.recStreak) el.recStreak.textContent = records.bestWinStreak;
    if (el.recRally) el.recRally.textContent = records.maxRally;
    if (el.recSupers) el.recSupers.textContent = records.totalSuperShots;
    if (el.trophiesCountBadge) el.trophiesCountBadge.textContent = `${unlockedTrophies.size} / ${TROPHIES.length}`;
    if (!el.trophiesGrid) return;
    el.trophiesGrid.innerHTML = '';

    for (let i = 0; i < TROPHIES.length; i++) {
      const t = TROPHIES[i];
      const unlocked = unlockedTrophies.has(t.id);
      const card = document.createElement('div');
      card.className = 'trophy-card ' + (unlocked ? 'unlocked' : 'locked');
      card.dataset.trophy = t.id;
      card.setAttribute('role', 'listitem');

      const medal = document.createElement('div'); medal.className = 'trophy-medal';
      medal.textContent = unlocked ? t.icon : '?';
      const info = document.createElement('div'); info.className = 'trophy-info';
      const top = document.createElement('div'); top.className = 'trophy-top';
      const nameEl = document.createElement('span'); nameEl.className = 'trophy-name'; nameEl.textContent = t.name;
      const tagEl = document.createElement('span');
      tagEl.className = 'skin-tag ' + (unlocked ? 'equipped' : 'locked');

      if (unlocked) {
        tagEl.textContent = 'LISTO';
      } else if (t.metric === 'skinsCount') {
        tagEl.textContent = `${unlockedSkins.size}/${t.target}`;
      } else if (t.metric === 'survivalBest') {
        tagEl.textContent = `${Math.min(game.survivalBest, t.target)}/${t.target}`;
      } else if (t.metric === 'playerLevel') {
        tagEl.textContent = `${Math.min(profile.level, t.target)}/${t.target}`;
      } else if (t.metric !== 'cleanSheet' && t.metric !== 'dailyComplete') {
        tagEl.textContent = `${Math.min(records[t.metric] || 0, t.target)}/${t.target}`;
      } else {
        tagEl.textContent = 'BLOQUEADO';
      }

      top.appendChild(nameEl); top.appendChild(tagEl);
      const desc = document.createElement('p'); desc.className = 'trophy-desc'; desc.textContent = t.desc;
      info.appendChild(top); info.appendChild(desc);
      card.appendChild(medal); card.appendChild(info);
      el.trophiesGrid.appendChild(card);
    }
  }

  function renderSettingsPanel() {
    resetConfirmArmed = false;
    if (el.resetProgressBtn) el.resetProgressBtn.textContent = 'BORRAR PROGRESO';
    const pairs = [
      [el.setMusicBtn, el.setMusicVal, !Music.muted],
      [el.setSfxBtn, el.setSfxVal, !Sound.muted],
      [el.setHapticsBtn, el.setHapticsVal, settings.haptics],
    ];
    for (let i = 0; i < pairs.length; i++) {
      const [btn, val, on] = pairs[i];
      if (!btn || !val) continue;
      btn.setAttribute('aria-pressed', String(on));
      val.textContent = on ? 'ON' : 'OFF';
      val.classList.toggle('on', on);
    }
  }

  function renderTournamentStepper() {
    if (!el.tournamentStepper) return;
    el.tournamentStepper.innerHTML = '';
    for (let i = 0; i < TOURNAMENT_ROUNDS.length; i++) {
      const r = TOURNAMENT_ROUNDS[i];
      const node = document.createElement('span');
      let cls = 'step-node', prefix = `${i + 1}.`;
      if (tournament.completedRounds[i]) { cls += ' done'; prefix = '✓'; }
      else if (i === tournament.currentRound) cls += ' current';
      node.className = cls;
      node.textContent = `${prefix} ${r.shortName}`;
      el.tournamentStepper.appendChild(node);
    }
  }

  function openTournamentIntermission(fromVictory, newlyUnlockedSkinId) {
    game.mode = MODES.TOURNAMENT;
    game.state = 'intermission';
    clearActiveTouches(); clearCallouts(); clearParticles(); clearRings();
    resetPaddles(); resetBall(false);

    const round = TOURNAMENT_ROUNDS[tournament.currentRound] || TOURNAMENT_ROUNDS[0];
    const arenaSkinId = getTournamentRoundSkin(tournament.currentRound);
    applySkin(arenaSkinId);
    syncModeOrbsToggles();
    updateHudLabels();
    updateScoreboard();
    renderTournamentStepper();

    if (fromVictory) {
      el.tournamentHeading.textContent = `¡RONDA ${round.index} SUPERADA!`;
      el.tournamentHeading.className = 'overlay-title compact-title win';
      el.tournamentPlayBtn.textContent = 'SIGUIENTE RONDA';
    } else {
      el.tournamentHeading.textContent = round.stageName;
      el.tournamentHeading.className = 'overlay-title compact-title';
      el.tournamentPlayBtn.textContent = round.index > 0 ? 'CONTINUAR RONDA' : 'COMENZAR TORNEO';
    }

    if (newlyUnlockedSkinId && SKINS[newlyUnlockedSkinId]) {
      el.tournamentUnlockBanner.textContent = `★ SKIN DESBLOQUEADA: ${SKINS[newlyUnlockedSkinId].name.toUpperCase()}`;
      el.tournamentUnlockBanner.classList.remove('hidden');
    } else {
      el.tournamentUnlockBanner.classList.add('hidden');
    }

    el.tournamentStageBadge.textContent = `RONDA ${round.index + 1} / ${TOURNAMENT_ROUNDS.length} · ${round.stageName}`;
    el.tournamentArenaName.textContent = SKINS[arenaSkinId].arenaTitle;
    el.tournamentRivalDesc.textContent = `Rival: ${round.rivalName} · ${round.aiStyle} · Primero a ${TOURNAMENT_WIN_SCORE}`;
    el.tournamentResetBtn.classList.toggle('hidden', tournament.currentRound === 0);

    setOverlay('intermission');
    renderStatic();
  }

  function openOnboarding() { game.state = 'onboarding'; setOverlay('onboarding'); renderStatic(); }
  function openQuickPlayMenu() {
    game.mode = MODES.VS_AI; game.state = 'quickplay';
    applySkin(equippedSkin); updateMenuUI(); setOverlay('quickplay'); renderStatic();
  }
  function openSetup2PMenu() {
    game.mode = MODES.TWO_P; game.state = 'setup-2p';
    applySkin(equippedSkin); updateMenuUI(); setOverlay('setup-2p'); renderStatic();
  }
  function openSetupSurvivalMenu() {
    game.mode = MODES.SURVIVAL; game.state = 'setup-survival';
    applySkin(equippedSkin); updateMenuUI(); setOverlay('setup-survival'); renderStatic();
  }
  function openOrbsGuide(returnState) {
    orbsGuideReturnState = returnState || game.state || 'menu';
    game.state = 'orbs-guide';
    renderOrbsGuide();
    setOverlay('orbs-guide');
    renderStatic();
  }
  function closeOrbsGuide() {
    const dest = orbsGuideReturnState;
    if (dest === 'intermission') openTournamentIntermission(false, null);
    else if (dest === 'quickplay') openQuickPlayMenu();
    else if (dest === 'setup-2p') openSetup2PMenu();
    else if (dest === 'setup-survival') openSetupSurvivalMenu();
    else if (dest === 'settings') openSettingsMenu();
    else goToMenu();
  }
  function openMissionsMenu() {
    game.state = 'missions'; applySkin(equippedSkin); renderMissionsPanel(); setOverlay('missions'); renderStatic();
  }
  function openSkinsMenu() {
    game.state = 'skins'; applySkin(equippedSkin); setShopTab(shopTab); setOverlay('skins'); renderStatic();
  }
  function openTrophiesMenu() {
    game.state = 'trophies'; applySkin(equippedSkin); renderTrophiesPanel(); setOverlay('trophies'); renderStatic();
  }
  function openSettingsMenu() {
    game.state = 'settings'; applySkin(equippedSkin); renderSettingsPanel(); setOverlay('settings'); renderStatic();
  }

  function setDifficulty(diff) {
    game.difficulty = DIFFICULTY[diff] ? diff : 'normal';
    el.diffBtns.forEach((b) => {
      const sel = b.dataset.diff === game.difficulty;
      b.classList.toggle('selected', sel);
      b.setAttribute('aria-checked', String(sel));
    });
    localStorage.setItem(STORAGE_KEYS.difficulty, game.difficulty);
    updateHudLabels();
  }

  function commitSurvivalRecord() {
    if (game.survivalHits > game.survivalBest) {
      game.survivalBest = game.survivalHits;
      game.survivalNewRecord = true;
      localStorage.setItem(STORAGE_KEYS.survivalBest, String(game.survivalBest));
      checkTrophies(true);
      return true;
    }
    return false;
  }

  function resetPaddle(p) {
    p.prevX = p.baseX; p.x = p.baseX; p.h = PADDLE_H; p.y = H / 2 - PADDLE_H / 2;
    p.vy = 0; p.flash = 0; p.lunge = 0; p.lungeTarget = 0;
    p.smashForwardTimer = 0; p.smashSwipeTimer = 0; p.smashSwipeDir = 0; p.smashFlash = 0;
    p.sizeTimer = 0; p.freezeTimer = 0; p.shield = false;
  }

  function resetAIForServe(servingTowardAI) {
    ai.reactTimer = 0; ai.thinkTimer = 0; ai.errorOffset = 0; ai.lastDir = 0;
    ai.aimDir = Math.random() < 0.5 ? -1 : 1;
    if (servingTowardAI && ball.vx > 0 && game.mode !== MODES.TWO_P) {
      const cfg = getActiveAIConfig();
      ai.lastDir = 1; ai.reactTimer = 0; ai.thinkTimer = 0.07;
      ai.errorOffset = rand(-1, 1) * Math.min(cfg.error * 0.25, 14);
      ai.target = clamp(predictBallY(ai.x - BALL_R) + ai.errorOffset, ai.h * 0.5, H - ai.h * 0.5);
    } else {
      ai.target = H / 2;
    }
  }

  function resetOrb() {
    orb.active = false; orb.pulse = 0; orb.spawnTimer = rand(ORB_SPAWN_MIN, ORB_SPAWN_MAX);
  }

  function resetPaddles() {
    resetPaddle(player); resetPaddle(ai);
    player.power = 0; ai.power = 0;
    resetAIForServe(false);
    resetControlState(controls[0]); resetControlState(controls[1]);
    updatePowerBars();
  }

  function resetBall(preserveSurvivalSpeed) {
    ball.x = W / 2; ball.y = H / 2; ball.vx = ball.vy = 0;
    const startSpeed = preserveSurvivalSpeed && game.mode === MODES.SURVIVAL
      ? Math.min(BALL_START_SPEED + (game.survivalLevel - 1) * 26, 700)
      : BALL_START_SPEED;
    ball.baseSpeed = startSpeed; ball.speed = startSpeed;
    ball.isSmash = false; ball.isFurious = false; ball.curve = 0; ball.emberTimer = 0; ball.lastHitBy = null;
    clearTrail(); game.rally = 0; game.shake = 0; game.hitStop = 0;
    resetOrb(); resetAIForServe(false);
  }

  function startMatch(modeOverride) {
    unlockAudio();
    if (gameoverSoundTimer) { clearTimeout(gameoverSoundTimer); gameoverSoundTimer = 0; }
    if (modeOverride) game.mode = modeOverride;

    game.scores.player = 0; game.scores.ai = 0;
    game.survivalHits = 0; game.survivalLevel = 1; game.survivalNewRecord = false;
    game.matchCoins = 0; game.matchXp = 0;
    game.lastUnlockedSkin = null; game.tournamentChampionRun = false;

    if (game.mode === MODES.TOURNAMENT) {
      game.winScore = TOURNAMENT_WIN_SCORE;
      applySkin(getTournamentRoundSkin(tournament.currentRound));
    } else {
      game.winScore = QUICK_WIN_SCORE;
      applySkin(equippedSkin);
    }

    clearParticles(); clearCallouts(); clearRings();
    resetPaddles(); updateHudLabels(); updateScoreboard();

    game.serveDir = game.mode === MODES.SURVIVAL ? -1 : (Math.random() < 0.5 ? -1 : 1);
    startCountdown(COUNTDOWN_TIME, false);
    setOverlay(null);
    startLoop();
  }

  function startNewTournament() {
    tournament.currentRound = 0;
    tournament.completedRounds = [false, false, false, false];
    saveTournamentProgress();
    openTournamentIntermission(false, null);
  }

  function startCountdown(duration = COUNTDOWN_TIME, preserveSurvivalSpeed = false) {
    resetBall(preserveSurvivalSpeed);
    game.state = 'countdown';
    game.countdown = duration;
    game.lastCountShown = 0;
    updatePauseBtn();
  }

  function serve() {
    const angle = rand(-SERVE_MAX_ANGLE, SERVE_MAX_ANGLE);
    ball.speed = ball.baseSpeed;
    ball.isSmash = false; ball.isFurious = false; ball.curve = 0; ball.lastHitBy = null;
    ball.vx = game.serveDir * Math.cos(angle) * ball.speed;
    ball.vy = Math.sin(angle) * ball.speed;
    game.state = 'playing';
    resetAIForServe(ball.vx > 0);
    updatePauseBtn();
    updatePowerBars();
  }

  function togglePause() {
    if (game.state === 'playing' || game.state === 'countdown') {
      game.pausedFrom = game.state; game.state = 'paused';
      clearActiveTouches();
      if (game.mode === MODES.TOURNAMENT) {
        const r = TOURNAMENT_ROUNDS[tournament.currentRound] || TOURNAMENT_ROUNDS[0];
        el.pauseSubtitle.textContent = `Torneo · Ronda ${r.index + 1}/4 (${r.stageName}) · ${activeSkin.arenaTitle}`;
      } else {
        el.pauseSubtitle.textContent = 'Tocá CONTINUAR para volver a la partida';
      }
      setOverlay('pause'); Sound.click(); renderStatic();
    } else if (game.state === 'paused') {
      unlockAudio(); game.state = game.pausedFrom || 'playing';
      setOverlay(null); Sound.click(); startLoop();
    }
  }

  function goToMenu() {
    if (gameoverSoundTimer) { clearTimeout(gameoverSoundTimer); gameoverSoundTimer = 0; }
    if (game.mode === MODES.SURVIVAL) commitSurvivalRecord();
    game.state = 'menu'; game.mode = MODES.TOURNAMENT;
    game.scores.player = game.scores.ai = 0;
    game.survivalHits = 0; game.survivalLevel = 1; game.survivalNewRecord = false;
    clearParticles(); clearCallouts(); clearRings();
    resetPaddles(); resetBall(false);
    applySkin(equippedSkin); updateMenuUI(); setOverlay('menu'); renderStatic();
  }

  function showRewardsStrip() {
    if (!el.resultRewards) return;
    if (game.matchCoins > 0 || game.matchXp > 0) {
      el.resultRewards.textContent =
        `+${game.matchCoins} ◈ · +${game.matchXp} XP · NV. ${profile.level} (${profile.xp}/${xpForLevel(profile.level)})`;
      el.resultRewards.classList.remove('hidden');
    } else {
      el.resultRewards.classList.add('hidden');
    }
  }

  function registerSurvivalHit(isBonus) {
    game.survivalHits += 1;
    advanceDailyMission('survivalRun', game.survivalHits);
    grantRewards(isBonus ? 5 : 1, isBonus ? 8 : 2, true);
    const brokeRecord = commitSurvivalRecord();
    const nextLevel = Math.floor(game.survivalHits / SURVIVAL_HITS_PER_LEVEL) + 1;
    const leveledUp = nextLevel > game.survivalLevel;

    if (leveledUp) {
      game.survivalLevel = nextLevel;
      el.targetLabel.textContent = `IA NV. ${game.survivalLevel}`;
      el.targetLabel.classList.add('level-up');
      Sound.levelUp();
      spawnCallout(`IA NIVEL ${game.survivalLevel} · ¡MÁS RÁPIDA!`, W / 2, 76, '#fb923c', 1.15);
      spawnSparks(ai.x, ai.y + ai.h / 2, -1, 14, COLOR_IDX_SMASH_ORANGE, 1.2);
    }

    if (brokeRecord) updateScoreboard('both');
    else if (leveledUp || isBonus) updateScoreboard('player');
    else el.scorePlayer.textContent = game.survivalHits;
  }

  function pointScored(who) {
    if (game.mode === MODES.SURVIVAL) {
      if (who === 'player') {
        registerSurvivalHit(true); Sound.score(true); game.shake = 8;
        spawnSparks(W, ball.y, -1, 18, COLOR_IDX_PLAYER, 1.4);
        spawnRing(W - 8, ball.y, 70, activeSkin.playerColor, 0.32);
        spawnCallout('¡IA SUPERADA! +1', W / 2, H / 2 - 48, activeSkin.playerColor, 0.95);
        game.serveDir = -1; startCountdown(SURVIVAL_RESERVE_COUNTDOWN, true);
      } else {
        Sound.score(false); game.shake = 10;
        spawnSparks(0, ball.y, 1, 20, COLOR_IDX_AI, 1.5);
        endSurvivalMatch();
      }
      return;
    }

    game.scores[who] += 1;
    if (who === 'player') { grantRewards(5, 8, true); advanceDailyMission('points', 1); }
    updateScoreboard(who); Sound.score(who === 'player'); game.shake = 9;

    const x = who === 'player' ? W : 0;
    spawnSparks(x, ball.y, who === 'player' ? -1 : 1, 20, who === 'player' ? COLOR_IDX_PLAYER : COLOR_IDX_AI, 1.5);
    spawnRing(x, ball.y, 80, who === 'player' ? activeSkin.playerColor : activeSkin.aiColor, 0.35);

    if (game.scores[who] >= game.winScore) {
      if (game.mode === MODES.TOURNAMENT) handleTournamentMatchEnd(who === 'player');
      else endMatch(who === 'player');
      return;
    }
    game.serveDir = who === 'player' ? 1 : -1;
    startCountdown(COUNTDOWN_TIME, false);
  }

  function handleTournamentMatchEnd(playerWon) {
    const round = TOURNAMENT_ROUNDS[tournament.currentRound] || TOURNAMENT_ROUNDS[0];

    if (playerWon) {
      tournament.completedRounds[round.index] = true;
      const unlockedNow = round.unlockSkin && unlockSkin(round.unlockSkin) ? round.unlockSkin : null;
      game.lastUnlockedSkin = unlockedNow;
      advanceDailyMission('tourneyWin', 1);

      if (round.index < TOURNAMENT_ROUNDS.length - 1) {
        tournament.currentRound = round.index + 1;
        saveTournamentProgress();
        recordOnePlayerMatchOutcome(true, game.scores.ai);
        gameoverSoundTimer = setTimeout(() => {
          gameoverSoundTimer = 0;
          if (unlockedNow) Sound.unlock();
          else Sound.win();
        }, 280);
        openTournamentIntermission(true, unlockedNow);
        return;
      }

      tournament.tournamentsWon += 1;
      tournament.currentRound = 0;
      tournament.completedRounds = [false, false, false, false];
      saveTournamentProgress();
      records.tournamentsWon = Math.max(records.tournamentsWon + 1, tournament.tournamentsWon);
      grantRewards(120, 150, true);
      recordOnePlayerMatchOutcome(true, game.scores.ai);
      game.tournamentChampionRun = true;

      game.state = 'gameover';
      clearActiveTouches(); clearCallouts(); clearRings(); resetBall(false); clearParticles();
      el.resultTitle.textContent = '¡GRAN CAMPEÓN!';
      el.resultTitle.className = 'overlay-title record';
      el.resultScore.textContent = `${game.scores.player} — ${game.scores.ai}`;
      showRewardsStrip();

      if (unlockedNow && SKINS[unlockedNow]) {
        el.resultUnlockBanner.textContent = `★ SKIN DESBLOQUEADA: ${SKINS[unlockedNow].name.toUpperCase()}`;
        el.resultUnlockBanner.classList.remove('hidden');
      } else {
        el.resultUnlockBanner.classList.add('hidden');
      }

      el.resultDetail.textContent = `Conquistaste las 4 arenas · Títulos ganados: ${tournament.tournamentsWon}`;
      el.resultDetail.classList.remove('hidden');
      el.restartBtn.textContent = 'NUEVO TORNEO';
      el.gameoverExtraBtn.textContent = 'TIENDA / SKINS';
      el.gameoverExtraBtn.classList.remove('hidden');

      gameoverSoundTimer = setTimeout(() => { gameoverSoundTimer = 0; if (unlockedNow) Sound.unlock(); else Sound.win(); }, 300);
      setOverlay('gameover'); renderStatic();
      return;
    }

    recordOnePlayerMatchOutcome(false, game.scores.ai);
    game.state = 'gameover';
    clearActiveTouches(); clearCallouts(); clearRings(); resetBall(false); clearParticles();
    el.resultTitle.textContent = 'ELIMINADO';
    el.resultTitle.className = 'overlay-title lose';
    el.resultScore.textContent = `${game.scores.player} — ${game.scores.ai}`;
    showRewardsStrip();
    el.resultUnlockBanner.classList.add('hidden');
    el.resultDetail.textContent = `Caíste en ${round.stageName} (Ronda ${round.index + 1}/4) ante ${round.rivalName}`;
    el.resultDetail.classList.remove('hidden');
    el.restartBtn.textContent = 'REINTENTAR RONDA';
    el.gameoverExtraBtn.textContent = 'NUEVO TORNEO';
    el.gameoverExtraBtn.classList.toggle('hidden', tournament.currentRound === 0);

    gameoverSoundTimer = setTimeout(() => { gameoverSoundTimer = 0; Sound.lose(); }, 300);
    setOverlay('gameover'); renderStatic();
  }

  function endMatch(playerWon) {
    game.state = 'gameover';
    clearActiveTouches(); clearCallouts(); clearRings(); resetBall(false); clearParticles();
    el.resultUnlockBanner.classList.add('hidden');
    el.resultDetail.classList.add('hidden');
    el.restartBtn.textContent = 'REVANCHA';
    el.gameoverExtraBtn.classList.add('hidden');

    if (game.mode === MODES.TWO_P) {
      grantRewards(15, 25, true);
      advanceDailyMission('matches', 1);
      el.resultTitle.textContent = playerWon ? '¡GANA J1!' : '¡GANA J2!';
      el.resultTitle.className = 'overlay-title ' + (playerWon ? 'win' : 'lose');
      el.resultScore.textContent = `${game.scores.player} — ${game.scores.ai}`;
      showRewardsStrip();
      gameoverSoundTimer = setTimeout(() => { gameoverSoundTimer = 0; Sound.win(); }, 320);
    } else {
      recordOnePlayerMatchOutcome(playerWon, game.scores.ai);
      el.resultTitle.textContent = playerWon ? '¡VICTORIA!' : 'DERROTA';
      el.resultTitle.className = 'overlay-title ' + (playerWon ? 'win' : 'lose');
      el.resultScore.textContent = `${game.scores.player} — ${game.scores.ai}`;
      showRewardsStrip();
      gameoverSoundTimer = setTimeout(() => { gameoverSoundTimer = 0; if (playerWon) Sound.win(); else Sound.lose(); }, 320);
    }
    setOverlay('gameover'); renderStatic();
  }

  function endSurvivalMatch() {
    const isNewRecord = game.survivalNewRecord && game.survivalHits > 0;
    commitSurvivalRecord();
    advanceDailyMission('matches', 1);
    grantRewards(Math.min(45, Math.floor(game.survivalHits * 1.5)), Math.min(65, game.survivalHits * 2), true);

    game.state = 'gameover';
    clearActiveTouches(); clearCallouts(); clearRings(); resetBall(false); clearParticles();
    const hitsWord = game.survivalHits === 1 ? 'GOLPE' : 'GOLPES';
    el.resultTitle.textContent = isNewRecord ? '¡NUEVO RÉCORD!' : 'FIN DE RACHA';
    el.resultTitle.className = 'overlay-title ' + (isNewRecord ? 'record' : 'lose');
    el.resultScore.textContent = `${game.survivalHits} ${hitsWord}`;
    showRewardsStrip();
    el.resultUnlockBanner.classList.add('hidden');
    el.resultDetail.textContent = `IA Nivel ${game.survivalLevel} · Récord: ${game.survivalBest}`;
    el.resultDetail.classList.remove('hidden');
    el.restartBtn.textContent = 'REINTENTAR';
    el.gameoverExtraBtn.classList.add('hidden');

    gameoverSoundTimer = setTimeout(() => { gameoverSoundTimer = 0; if (isNewRecord) Sound.win(); else Sound.lose(); }, 320);
    setOverlay('gameover'); renderStatic();
  }

  // ==========================================================
  //  Partículas (pool fijo sin Garbage Collection)
  // ==========================================================
  function spawnSparks(x, y, dir, count, colorIdx, power = 1) {
    const budget = Math.min(count, MAX_PARTICLES - particleCount);
    for (let i = 0; i < budget; i++) {
      const idx = particleCount++;
      const a = rand(-Math.PI / 2.6, Math.PI / 2.6);
      const s = rand(120, 400) * power;
      const life = rand(0.22, 0.52);
      pX[idx] = x; pY[idx] = y;
      pVx[idx] = Math.cos(a) * s * dir; pVy[idx] = Math.sin(a) * s;
      pLife[idx] = life; pInvMax[idx] = 1 / life;
      pSize[idx] = rand(2.2, 4.6); pColor[idx] = colorIdx;
    }
  }

  function updateParticles(dt) {
    if (particleCount === 0) return;
    const drag = Math.pow(0.04, dt);
    let i = particleCount - 1;
    while (i >= 0) {
      const life = pLife[i] - dt;
      if (life <= 0) {
        const last = --particleCount;
        if (i !== last) {
          pX[i] = pX[last]; pY[i] = pY[last]; pVx[i] = pVx[last]; pVy[i] = pVy[last];
          pLife[i] = pLife[last]; pInvMax[i] = pInvMax[last]; pSize[i] = pSize[last]; pColor[i] = pColor[last];
        }
      } else {
        pLife[i] = life; pVx[i] *= drag; pVy[i] *= drag;
        pX[i] += pVx[i] * dt; pY[i] += pVy[i] * dt;
      }
      i--;
    }
  }

  // ==========================================================
  //  8 Orbes de Poder en Cancha (activables por modo)
  // ==========================================================
  function setPaddleHeight(p, targetH) {
    const center = p.y + p.h * 0.5;
    p.h = targetH;
    p.y = clamp(center - p.h * 0.5, 0, H - p.h);
  }

  function applyOrbEffect(collector, rival, typeObj) {
    if (typeObj.type === 'big') {
      setPaddleHeight(collector, PADDLE_BIG_H);
      collector.sizeTimer = ORB_BIG_DURATION;
    } else if (typeObj.type === 'shrink') {
      setPaddleHeight(rival, PADDLE_SMALL_H);
      rival.sizeTimer = ORB_SHRINK_DURATION;
    } else if (typeObj.type === 'shield') {
      collector.shield = true;
    } else if (typeObj.type === 'charge') {
      const prev = collector.power;
      collector.power = Math.min(100, collector.power + 50);
      updatePowerBars();
      if (prev < 100 && collector.power >= 100) Sound.powerReady();
    } else if (typeObj.type === 'freeze') {
      rival.freezeTimer = ORB_FREEZE_DURATION;
    } else if (typeObj.type === 'turbo') {
      const dir = collector === player ? 1 : -1;
      ball.speed = Math.min(Math.max(ball.speed * 1.32, 860), SMASH_MAX_SPEED);
      ball.isSmash = true;
      const angle = Math.atan2(ball.vy, Math.abs(ball.vx) || 1);
      ball.vx = dir * Math.cos(angle) * ball.speed;
      ball.vy = Math.sin(angle) * ball.speed;
      game.shake = Math.max(game.shake, 6);
    } else if (typeObj.type === 'magnet') {
      ball.isSmash = true;
      ball.curve = (ball.y > H / 2 ? -1 : 1) * 340;
    } else if (typeObj.type === 'goldorb') {
      const prev = collector.power;
      collector.power = Math.min(100, collector.power + 25);
      updatePowerBars();
      if (prev < 100 && collector.power >= 100) Sound.powerReady();
      if (collector === player) grantRewards(25, 25, true);
    }
  }

  function updateOrb(dt) {
    if (player.sizeTimer > 0) {
      player.sizeTimer -= dt;
      if (player.sizeTimer <= 0) { player.sizeTimer = 0; setPaddleHeight(player, PADDLE_H); }
    }
    if (ai.sizeTimer > 0) {
      ai.sizeTimer -= dt;
      if (ai.sizeTimer <= 0) { ai.sizeTimer = 0; setPaddleHeight(ai, PADDLE_H); }
    }
    if (player.freezeTimer > 0) player.freezeTimer = Math.max(0, player.freezeTimer - dt);
    if (ai.freezeTimer > 0) ai.freezeTimer = Math.max(0, ai.freezeTimer - dt);

    if (!areOrbsEnabledForMode(game.mode)) {
      orb.active = false;
      return;
    }

    if (!orb.active) {
      orb.spawnTimer -= dt;
      if (orb.spawnTimer <= 0 && game.rally >= 1) {
        const pick = ORB_TYPES[Math.floor(Math.random() * ORB_TYPES.length)];
        orb.active = true; orb.type = pick.type; orb.symbol = pick.symbol;
        orb.color = pick.color; orb.label = pick.label;
        orb.x = rand(W * 0.35, W * 0.65); orb.y = rand(105, H - 105); orb.pulse = 0;
        spawnRing(orb.x, orb.y, 44, orb.color, 0.3);
      }
      return;
    }

    orb.pulse += dt * 4.5;
    const dx = ball.x - orb.x, dy = ball.y - orb.y;
    const hitR = orb.r + BALL_R + 2;
    if (dx * dx + dy * dy <= hitR * hitR) {
      const collectorIsPlayer = ball.lastHitBy !== 'ai';
      const collector = collectorIsPlayer ? player : ai;
      const rival = collectorIsPlayer ? ai : player;
      const typeObj = ORB_TYPES.find((o) => o.type === orb.type) || ORB_TYPES[0];
      applyOrbEffect(collector, rival, typeObj);

      if (collectorIsPlayer) {
        records.totalOrbs += 1;
        saveRecords();
        grantRewards(4, 6, true);
        advanceDailyMission('orbs', 1);
        checkTrophies(true);
      }

      Sound.orbPickup();
      triggerHaptic(20);
      spawnSparks(orb.x, orb.y, ball.vx >= 0 ? 1 : -1, 14, COLOR_IDX_ACCENT, 1.15);
      spawnRing(orb.x, orb.y, 64, orb.color, 0.32);
      spawnCallout(orb.label, clamp(orb.x, 128, W - 128), clamp(orb.y - 26, 44, H - 30), orb.color, 0.9);
      orb.active = false;
      orb.spawnTimer = rand(ORB_SPAWN_MIN, ORB_SPAWN_MAX);
    }
  }

  // ==========================================================
  //  Física: Smash, Barra de Poder, Pelota Furiosa y Escudo
  // ==========================================================
  function circleRectHit(p) {
    const minX = p.prevX < p.x ? p.prevX : p.x;
    const maxX = (p.prevX > p.x ? p.prevX : p.x) + p.w;
    const cx = clamp(ball.x, minX, maxX);
    const cy = clamp(ball.y, p.y, p.y + p.h);
    const dx = ball.x - cx, dy = ball.y - cy;
    return dx * dx + dy * dy <= BALL_R * BALL_R;
  }

  function hitPaddle(p, dir) {
    const rel = clamp((ball.y - (p.y + p.h / 2)) / (p.h / 2 + BALL_R), -1, 1);
    const isHuman = (p === player) || (game.mode === MODES.TWO_P);
    const isFuriousTrigger = isHuman && p.power >= 100;
    const isForwardSmash = isHuman && p.smashForwardTimer > 0;
    const isSwipeSmash = isHuman && p.smashSwipeTimer > 0;
    const isVelocitySmash = isHuman && Math.abs(p.vy) >= SMASH_PADDLE_VY;
    const isEdgeSmash = isHuman && Math.abs(rel) >= SMASH_EDGE_REL;
    const isSmash = !isFuriousTrigger && (isForwardSmash || isSwipeSmash || isVelocitySmash || isEdgeSmash);

    ball.baseSpeed = Math.min(ball.baseSpeed * BALL_SPEEDUP, BALL_MAX_SPEED);
    ball.lastHitBy = p === player ? 'player' : 'ai';

    const maxAngle = isFuriousTrigger ? MAX_BOUNCE_ANGLE * 0.72 : isSmash ? MAX_BOUNCE_ANGLE * 0.85 : MAX_BOUNCE_ANGLE;
    const angle = rel * maxAngle;

    let curveDir = 0;
    if (isSwipeSmash && p.smashSwipeDir !== 0) curveDir = p.smashSwipeDir;
    else if (Math.abs(p.vy) > 90) curveDir = Math.sign(p.vy);
    else if (Math.abs(rel) > 0.12) curveDir = Math.sign(rel);
    else curveDir = ball.y > H / 2 ? -1 : 1;

    if (isFuriousTrigger) {
      p.power = 0; updatePowerBars();
      ball.speed = clamp(ball.baseSpeed * FURIOUS_SPEED_MULT, FURIOUS_MIN_SPEED, FURIOUS_MAX_SPEED);
      ball.isFurious = true; ball.isSmash = true; ball.emberTimer = 0;
      ball.curve = curveDir * FURIOUS_CURVE_ACCEL;
      p.smashForwardTimer = 0; p.smashSwipeTimer = 0; p.smashFlash = 1;
      game.hitStop = 0.06;

      triggerHaptic(40);
      records.totalSuperShots += 1;
      saveRecords();
      if (p === player) { grantRewards(8, 12, true); advanceDailyMission('furious', 1); }
      checkTrophies(true);
    } else if (isSmash) {
      ball.speed = Math.min(Math.max(ball.baseSpeed * SMASH_SPEED_MULT, SMASH_MIN_SPEED), SMASH_MAX_SPEED);
      ball.isFurious = false; ball.isSmash = true; ball.emberTimer = 0;
      ball.curve = curveDir * ((isForwardSmash && isSwipeSmash) ? SMASH_CURVE_COMBO : SMASH_CURVE_BASE);
      p.smashForwardTimer = 0; p.smashSwipeTimer = 0; p.smashFlash = 1;
      game.hitStop = 0.03;

      if (p === player) {
        records.totalSmashes += 1;
        saveRecords();
        grantRewards(2, 4, true);
        advanceDailyMission('smash', 1);
        checkTrophies(true);
      }

      const prevPower = p.power;
      p.power = Math.min(100, p.power + POWER_PER_SMASH);
      updatePowerBars();
      if (prevPower < 100 && p.power >= 100) {
        Sound.powerReady();
        spawnCallout('¡PODER 100%!', clamp(p.x + dir * 64, 90, W - 90), clamp(ball.y + 28, 44, H - 30), '#fde047', 0.85);
      }
    } else {
      ball.speed = ball.baseSpeed;
      ball.isFurious = false; ball.isSmash = false; ball.curve = 0;
    }

    ball.vx = dir * Math.cos(angle) * ball.speed;
    ball.vy = Math.sin(angle) * ball.speed;
    ball.x = dir > 0 ? p.x + p.w + BALL_R : p.x - BALL_R;

    game.rally++;
    advanceDailyMission('rally', game.rally);
    if (game.rally > records.maxRally) {
      records.maxRally = game.rally;
      saveRecords();
      checkTrophies(true);
    }
    p.flash = 1;

    if (isFuriousTrigger) {
      Sound.superShot();
      spawnSparks(ball.x, ball.y, dir, 18, COLOR_IDX_SMASH_ORANGE, 1.7);
      spawnSparks(ball.x, ball.y, dir, 14, COLOR_IDX_SMASH_RED, 1.4);
      spawnRing(ball.x, ball.y, 76, '#f97316', 0.34);
      game.shake = Math.max(game.shake, 11.5);
      spawnCallout('¡PELOTA FURIOSA!', clamp(ball.x + dir * 82, 110, W - 110), clamp(ball.y - 30, 44, H - 30), '#fef08a', 0.85);
    } else if (isSmash) {
      Sound.smash();
      spawnSparks(ball.x, ball.y, dir, 14, COLOR_IDX_SMASH_ORANGE, 1.45);
      spawnSparks(ball.x, ball.y, dir, 8, COLOR_IDX_SMASH_RED, 1.15);
      spawnRing(ball.x, ball.y, 50, '#fb923c', 0.25);
      game.shake = Math.max(game.shake, 7.5);
      spawnCallout('¡SMASH!', clamp(ball.x + dir * 56, 84, W - 84), clamp(ball.y - 28, 44, H - 30), '#fb923c', 0.65);
    } else {
      const ratio = clamp((ball.speed - BALL_START_SPEED) / (BALL_MAX_SPEED - BALL_START_SPEED), 0, 1);
      Sound.paddle(ratio);
      spawnSparks(ball.x, ball.y, dir, 8 + Math.round(ratio * 6), p === player ? COLOR_IDX_PLAYER : COLOR_IDX_AI);
      spawnRing(ball.x, ball.y, 32, p === player ? activeSkin.playerColor : activeSkin.aiColor, 0.2);
      game.shake = Math.max(game.shake, 2 + ratio * 3.5);
    }

    if (game.mode === MODES.SURVIVAL) registerSurvivalHit(false);
  }

  function updateBall(dt) {
    const steps = Math.max(1, Math.ceil((ball.speed * dt) / (BALL_R * 0.5)));
    const sdt = dt / steps;

    for (let i = 0; i < steps; i++) {
      if (ball.isSmash && ball.curve !== 0) {
        ball.vy += ball.curve * sdt;
        const maxVy = ball.speed * 0.78;
        ball.vy = clamp(ball.vy, -maxVy, maxVy);
        const vxMag = Math.sqrt(Math.max(1, ball.speed * ball.speed - ball.vy * ball.vy));
        ball.vx = (ball.vx >= 0 ? 1 : -1) * vxMag;
      }

      ball.x += ball.vx * sdt;
      ball.y += ball.vy * sdt;

      if (ball.y - BALL_R < 0) {
        ball.y = BALL_R + (BALL_R - ball.y);
        ball.vy = Math.abs(ball.vy);
        if (ball.isSmash) ball.curve = ball.curve < 0 ? -ball.curve * 0.4 : ball.curve * 0.65;
        Sound.wall();
        spawnSparks(ball.x, 0, 1, 4, ball.isSmash ? COLOR_IDX_SMASH_ORANGE : COLOR_IDX_ACCENT, 0.55);
      } else if (ball.y + BALL_R > H) {
        ball.y = H - BALL_R - (ball.y + BALL_R - H);
        ball.vy = -Math.abs(ball.vy);
        if (ball.isSmash) ball.curve = ball.curve > 0 ? -ball.curve * 0.4 : ball.curve * 0.65;
        Sound.wall();
        spawnSparks(ball.x, H, 1, 4, ball.isSmash ? COLOR_IDX_SMASH_ORANGE : COLOR_IDX_ACCENT, 0.55);
      }

      const pMinX = player.prevX < player.x ? player.prevX : player.x;
      const aMaxX = (ai.prevX > ai.x ? ai.prevX : ai.x) + ai.w;
      if (ball.vx < 0 && ball.x >= pMinX && circleRectHit(player)) hitPaddle(player, 1);
      else if (ball.vx > 0 && ball.x <= aMaxX && circleRectHit(ai)) hitPaddle(ai, -1);

      if (ball.vx < 0 && player.shield && ball.x - BALL_R <= 8) {
        player.shield = false;
        ball.x = 8 + BALL_R; ball.speed = ball.baseSpeed;
        ball.isFurious = false; ball.isSmash = false; ball.curve = 0;
        ball.vx = Math.abs(ball.vx) || ball.speed; ball.lastHitBy = 'player';
        game.hitStop = 0.04; game.shake = Math.max(game.shake, 8.5);
        advanceDailyMission('shieldSave', 1);
        Sound.shieldBreak(); triggerHaptic(30);
        spawnSparks(10, ball.y, 1, 20, COLOR_IDX_PLAYER, 1.4);
        spawnRing(10, ball.y, 68, '#38bdf8', 0.34);
        spawnCallout('¡ESCUDO SALVADOR!', 126, clamp(ball.y - 24, 44, H - 30), '#38bdf8', 0.85);
      } else if (ball.vx > 0 && ai.shield && ball.x + BALL_R >= W - 8) {
        ai.shield = false;
        ball.x = W - 8 - BALL_R; ball.speed = ball.baseSpeed;
        ball.isFurious = false; ball.isSmash = false; ball.curve = 0;
        ball.vx = -(Math.abs(ball.vx) || ball.speed); ball.lastHitBy = 'ai';
        game.hitStop = 0.04; game.shake = Math.max(game.shake, 8.5);
        Sound.shieldBreak();
        spawnSparks(W - 10, ball.y, -1, 20, COLOR_IDX_AI, 1.4);
        spawnRing(W - 10, ball.y, 68, '#38bdf8', 0.34);
        spawnCallout('¡ESCUDO ROTO!', W - 116, clamp(ball.y - 24, 44, H - 30), '#38bdf8', 0.85);
      }

      if (ball.x + BALL_R < 0 || ball.x - BALL_R > W) {
        pointScored(ball.x < 0 ? 'ai' : 'player');
        return;
      }
    }

    if (ball.isFurious || ball.isSmash) {
      ball.emberTimer -= dt;
      if (ball.emberTimer <= 0) {
        ball.emberTimer = ball.isFurious ? FURIOUS_EMBER_INTERVAL : SMASH_EMBER_INTERVAL;
        spawnSparks(ball.x, ball.y, ball.vx >= 0 ? -1 : 1, ball.isFurious ? 2 : 1,
          Math.random() < 0.55 ? COLOR_IDX_SMASH_ORANGE : COLOR_IDX_SMASH_RED,
          ball.isFurious ? 0.65 : 0.35);
      }
    }
  }

  // ==========================================================
  //  Jugadores e IA (desvinculada + efecto hielo + fix saque)
  // ==========================================================
  function triggerForwardLunge(paddle) {
    paddle.smashForwardTimer = SMASH_FORWARD_WINDOW;
    paddle.lungeTarget = MAX_LUNGE_X;
  }

  function updateHumanPaddle(paddle, ctrl, dir, dt, now) {
    const keyDir = (ctrl.down ? 1 : 0) - (ctrl.up ? 1 : 0);
    const speedScale = paddle.freezeTimer > 0 ? 0.52 : 1;
    let targetVy;

    if (keyDir !== 0) {
      ctrl.pointerActive = false;
      targetVy = keyDir * PLAYER_SPEED * speedScale;
    } else if (ctrl.pointerActive) {
      const diff = ctrl.pointerY - (paddle.y + paddle.h / 2);
      const maxPtr = PLAYER_POINTER_SPEED * speedScale;
      targetVy = clamp(diff * 22 * speedScale, -maxPtr, maxPtr);
    } else {
      targetVy = 0;
    }

    const smoothing = ctrl.pointerActive ? 1 : 1 - Math.pow(0.0001, dt);
    paddle.vy += (targetVy - paddle.vy) * smoothing;
    paddle.y = clamp(paddle.y + paddle.vy * dt, 0, H - paddle.h);
    if (paddle.y === 0 || paddle.y === H - paddle.h) {
      if ((paddle.y === 0 && paddle.vy < 0) || (paddle.y > 0 && paddle.vy > 0)) paddle.vy = 0;
    }

    if (ctrl.lastTime && now - ctrl.lastTime > 45) {
      const decay = Math.pow(0.002, dt);
      ctrl.smoothVy *= decay; ctrl.smoothVxForward *= decay; ctrl.swipeDistY *= decay;
    }
    if (ctrl.touchId !== null || ctrl.pointerActive) {
      ctrl.anchorX += (ctrl.lastX - ctrl.anchorX) * Math.min(1, dt * 6.5);
    }

    if (paddle.smashForwardTimer > 0) paddle.smashForwardTimer = Math.max(0, paddle.smashForwardTimer - dt);
    else paddle.lungeTarget = Math.max(0, paddle.lungeTarget - dt * 130);
    if (paddle.smashSwipeTimer > 0) paddle.smashSwipeTimer = Math.max(0, paddle.smashSwipeTimer - dt);

    paddle.prevX = paddle.x;
    paddle.lunge += (paddle.lungeTarget - paddle.lunge) * Math.min(1, dt * 26);
    if (paddle.lunge < 0.15 && paddle.lungeTarget === 0) paddle.lunge = 0;
    paddle.x = paddle.baseX + paddle.lunge * dir;
  }

  function predictBallY(targetX) {
    if (ball.vx === 0) return ball.y;
    const t = (targetX - ball.x) / ball.vx;
    if (t < 0) return ball.y;
    const minY = BALL_R, span = H - 2 * BALL_R;
    let rel = (ball.y + ball.vy * t - minY) % (2 * span);
    if (rel < 0) rel += 2 * span;
    return minY + (rel > span ? 2 * span - rel : rel);
  }

  function getActiveAIConfig() {
    if (game.mode === MODES.TOURNAMENT) return (TOURNAMENT_ROUNDS[tournament.currentRound] || TOURNAMENT_ROUNDS[0]).ai;
    if (game.mode === MODES.SURVIVAL) return getSurvivalAIConfig(game.survivalLevel);
    return DIFFICULTY[game.difficulty];
  }

  function updateAI(dt) {
    const cfg = getActiveAIConfig();
    const center = ai.y + ai.h / 2;

    if (game.state === 'playing') {
      const dir = Math.sign(ball.vx);
      const isServeBall = game.rally === 0;

      if (dir !== ai.lastDir) {
        ai.lastDir = dir;
        ai.thinkTimer = 0;
        ai.aimDir = Math.random() < 0.5 ? -1 : 1;

        if (isServeBall && dir > 0) {
          ai.reactTimer = 0;
          ai.errorOffset = rand(-1, 1) * Math.min(cfg.error * 0.25, 14);
        } else {
          ai.reactTimer = cfg.reaction * rand(0.7, 1.35);
          const speedFactor = 1 + ((ball.speed - BALL_START_SPEED) / BALL_START_SPEED) * 0.9;
          ai.errorOffset = rand(-1, 1) * cfg.error * speedFactor;
          const mistakeChance = cfg.mistakeChance !== undefined ? cfg.mistakeChance : 0.08;
          if (Math.random() < mistakeChance) ai.errorOffset *= 1.75;
        }
      }

      if (ai.reactTimer > 0) {
        ai.reactTimer -= dt;
      } else {
        ai.thinkTimer -= dt;
        if (ai.thinkTimer <= 0) {
          ai.thinkTimer = isServeBall ? 0.06 : cfg.reaction * 0.6;
          if (dir > 0) {
            const targetX = ai.x - BALL_R;
            const exactY = predictBallY(targetX);
            if (isServeBall) {
              ai.target = clamp(exactY + ai.errorOffset, ai.h * 0.5, H - ai.h * 0.5);
            } else {
              const distFrac = clamp((ai.x - ball.x) / W, 0, 1);
              const err = ai.errorOffset * (0.55 + 0.45 * distFrac);
              const wallAnt = cfg.wallAnticipation !== undefined ? cfg.wallAnticipation : 1;
              let predictedY = exactY;
              if (wallAnt < 1 && ball.vx > 0) {
                const t = Math.max(0, (targetX - ball.x) / ball.vx);
                const naiveY = clamp(ball.y + ball.vy * t, BALL_R, H - BALL_R);
                predictedY = naiveY + (exactY - naiveY) * wallAnt;
              }
              const edgeOffset = cfg.edgeAim > 0 ? -ai.aimDir * (ai.h * 0.34) * cfg.edgeAim : 0;
              ai.target = clamp(predictedY + edgeOffset + err, ai.h * 0.5, H - ai.h * 0.5);
            }
          } else {
            ai.target = H / 2 + (ball.y - H / 2) * 0.3;
          }
        }
      }
    } else {
      ai.target = H / 2;
    }

    const freezeScale = ai.freezeTimer > 0 ? 0.48 : 1;
    const maxSpeed = cfg.maxSpeed * freezeScale;
    const diff = ai.target - center;
    const desired = Math.abs(diff) < 5 ? 0 : clamp(diff * 7, -maxSpeed, maxSpeed);
    const maxDv = cfg.accel * freezeScale * dt;
    ai.vy += clamp(desired - ai.vy, -maxDv, maxDv);
    ai.y += ai.vy * dt;
    ai.prevX = ai.baseX; ai.x = ai.baseX;
    if (ai.y < 0) { ai.y = 0; ai.vy = 0; }
    if (ai.y > H - ai.h) { ai.y = H - ai.h; ai.vy = 0; }
  }

  // ==========================================================
  //  Actualización
  // ==========================================================
  function update(dt, now) {
    if (game.hitStop > 0) {
      game.hitStop = Math.max(0, game.hitStop - dt);
      updateParticles(dt * 0.35);
      updateRings(dt * 0.6);
      updateCallouts(dt * 0.5);
      if (game.shake > 0) game.shake = Math.max(0, game.shake - dt * 25);
      return;
    }

    if (game.state === 'countdown') {
      updateHumanPaddle(player, controls[0], 1, dt, now);
      if (game.mode === MODES.TWO_P) updateHumanPaddle(ai, controls[1], -1, dt, now);
      else updateAI(dt);
      game.countdown -= dt;
      const shown = Math.ceil(game.countdown);
      if (shown !== game.lastCountShown && shown > 0) { game.lastCountShown = shown; Sound.countdown(false); }
      if (game.countdown <= 0) { Sound.countdown(true); serve(); }
    } else if (game.state === 'playing') {
      updateHumanPaddle(player, controls[0], 1, dt, now);
      if (game.mode === MODES.TWO_P) updateHumanPaddle(ai, controls[1], -1, dt, now);
      else updateAI(dt);
      updateOrb(dt);
      updateBall(dt);
      if (game.state === 'playing') pushTrail(ball.x, ball.y, ball.isFurious ? 2 : ball.isSmash ? 1 : 0);
    }

    updateParticles(dt); updateRings(dt); updateCallouts(dt);
    if (game.shake > 0) game.shake = Math.max(0, game.shake - dt * 40);
    if (player.flash > 0) player.flash = Math.max(0, player.flash - dt * 4.5);
    if (ai.flash > 0) ai.flash = Math.max(0, ai.flash - dt * 4.5);
    if (player.smashFlash > 0) player.smashFlash = Math.max(0, player.smashFlash - dt * 3.2);
    if (ai.smashFlash > 0) ai.smashFlash = Math.max(0, ai.smashFlash - dt * 3.2);
  }

  // ==========================================================
  //  Renderizado ligero (cero shadowBlur en runtime)
  // ==========================================================
  function drawCourtCombo() {
    if (game.state !== 'playing' || game.rally < 4) return;
    const isFever = game.rally >= 10;
    ctx.save();
    ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
    ctx.globalAlpha = isFever ? 0.28 : 0.16;
    ctx.fillStyle = isFever ? '#fb923c' : activeSkin.playerColor;
    ctx.font = activeSkin.pixelated
      ? '900 42px "Courier New", ui-monospace, monospace'
      : '900 44px "Segoe UI", system-ui, Roboto, sans-serif';
    ctx.fillText(`×${game.rally}`, W / 2, H / 2);
    if (isFever) {
      ctx.font = '800 13px "Segoe UI", system-ui, Roboto, sans-serif';
      ctx.fillText('¡FIEBRE!', W / 2, H / 2 + 32);
    }
    ctx.restore();
  }

  function drawShields() {
    if (player.shield) {
      ctx.fillStyle = 'rgba(56, 189, 248, 0.22)'; ctx.fillRect(0, 0, 12, H);
      ctx.fillStyle = '#38bdf8'; ctx.fillRect(4, 0, 4, H);
    }
    if (ai.shield) {
      ctx.fillStyle = 'rgba(56, 189, 248, 0.22)'; ctx.fillRect(W - 12, 0, 12, H);
      ctx.fillStyle = '#38bdf8'; ctx.fillRect(W - 8, 0, 4, H);
    }
  }

  function drawOrb() {
    if (!orb.active) return;
    const r = orb.r * (1 + Math.sin(orb.pulse) * 0.1);
    ctx.fillStyle = orb.color;
    ctx.globalAlpha = 0.16; ctx.beginPath(); ctx.arc(orb.x, orb.y, r + 11, 0, Math.PI * 2); ctx.fill();
    ctx.globalAlpha = 0.34; ctx.beginPath(); ctx.arc(orb.x, orb.y, r + 4, 0, Math.PI * 2); ctx.fill();
    ctx.globalAlpha = 0.92; ctx.beginPath(); ctx.arc(orb.x, orb.y, r - 2, 0, Math.PI * 2); ctx.fill();
    ctx.globalAlpha = 1;
    ctx.fillStyle = '#0b0f19';
    ctx.font = '900 18px "Segoe UI", system-ui, Roboto, sans-serif';
    ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
    ctx.fillText(orb.symbol, orb.x, orb.y + 1);
  }

  function drawRings() {
    for (let i = 0; i < MAX_RINGS; i++) {
      const r = rings[i];
      if (!r.active) continue;
      ctx.globalAlpha = clamp((r.life / r.maxLife) * 0.75, 0, 1);
      ctx.strokeStyle = r.color; ctx.lineWidth = 2.5;
      ctx.beginPath(); ctx.arc(r.x, r.y, r.r, 0, Math.PI * 2); ctx.stroke();
    }
    ctx.globalAlpha = 1;
  }

  function drawPaddle(p, baseSprite, flashSprite) {
    const scaleY = p.h / PADDLE_H;
    const padY = PADDLE_PAD * scaleY;
    const dx = p.x - PADDLE_PAD;
    const dy = p.y - padY;
    const drawH = p.h + padY * 2;
    ctx.drawImage(baseSprite, dx, dy, PADDLE_SPRITE_W, drawH);

    if (p.freezeTimer > 0) {
      ctx.globalAlpha = 0.65;
      ctx.drawImage(activeSprites.paddleFreeze, dx, dy, PADDLE_SPRITE_W, drawH);
      ctx.globalAlpha = 1;
    }

    const chargeAlpha = Math.max(p.smashFlash, (p.lunge / MAX_LUNGE_X) * 0.55);
    if (chargeAlpha > 0.04) {
      ctx.globalAlpha = clamp(chargeAlpha, 0, 0.9);
      ctx.drawImage(activeSprites.paddleSmash, dx, dy, PADDLE_SPRITE_W, drawH);
      ctx.globalAlpha = 1;
    }

    if (p.flash > 0.01) {
      ctx.globalAlpha = p.flash;
      ctx.drawImage(flashSprite, dx, dy, PADDLE_SPRITE_W, drawH);
      ctx.globalAlpha = 1;
    }
  }

  function getNormalTrailSprite(slotIndex) {
    if (equippedTrail === 'prism') return CUSTOM_TRAIL_SPRITES.prism[slotIndex % 4];
    if (CUSTOM_TRAIL_SPRITES[equippedTrail]) return CUSTOM_TRAIL_SPRITES[equippedTrail];
    return activeSprites.trailDot;
  }

  function drawBall() {
    if (trailCount > 0) {
      const startSlot = TRAIL_LENGTH - trailCount;
      for (let i = 0; i < trailCount; i++) {
        const idx = (trailHead - trailCount + i + TRAIL_LENGTH) % TRAIL_LENGTH;
        const slot = startSlot + i;
        const stateCode = trailSmash[idx];
        const size = stateCode === 2 ? TRAIL_FURIOUS_SIZES[slot] : stateCode === 1 ? TRAIL_SMASH_SIZES[slot] : TRAIL_SIZES[slot];
        ctx.globalAlpha = stateCode === 2 ? Math.min(0.92, TRAIL_ALPHAS[slot] * 1.85) : stateCode === 1 ? TRAIL_ALPHAS[slot] * 1.35 : TRAIL_ALPHAS[slot];
        const sprite = stateCode > 0 ? activeSprites.trailDotSmash : getNormalTrailSprite(idx);
        ctx.drawImage(sprite, trailX[idx] - size * 0.5, trailY[idx] - size * 0.5, size, size);
      }
      ctx.globalAlpha = 1;
    }

    if (ball.isFurious) {
      const bx = ball.x, by = ball.y;
      ctx.fillStyle = '#ef4444';
      ctx.globalAlpha = 0.16; ctx.beginPath(); ctx.arc(bx, by, 34, 0, Math.PI * 2); ctx.fill();
      ctx.globalAlpha = 0.30; ctx.beginPath(); ctx.arc(bx, by, 24, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = '#f97316';
      ctx.globalAlpha = 0.58; ctx.beginPath(); ctx.arc(bx, by, 16.5, 0, Math.PI * 2); ctx.fill();
      ctx.fillStyle = '#fdba74';
      ctx.globalAlpha = 0.88; ctx.beginPath(); ctx.arc(bx, by, 11.5, 0, Math.PI * 2); ctx.fill();
      ctx.globalAlpha = 1; ctx.fillStyle = '#ffffff';
      ctx.beginPath(); ctx.arc(bx, by, BALL_R + 1.5, 0, Math.PI * 2); ctx.fill();
    } else if (ball.isSmash) {
      ctx.drawImage(activeSprites.ballSmash, ball.x - BALL_SMASH_SPRITE_HALF, ball.y - BALL_SMASH_SPRITE_HALF, BALL_SMASH_SPRITE_SIZE, BALL_SMASH_SPRITE_SIZE);
    } else {
      ctx.drawImage(activeSprites.ball, ball.x - BALL_SPRITE_HALF, ball.y - BALL_SPRITE_HALF, BALL_SPRITE_SIZE, BALL_SPRITE_SIZE);
    }
  }

  function drawParticles() {
    if (particleCount === 0) return;
    const palette = activeSkin.particles;
    let lastColor = -1;
    for (let i = 0; i < particleCount; i++) {
      const cIdx = pColor[i];
      if (cIdx !== lastColor) { ctx.fillStyle = palette[cIdx] || palette[0]; lastColor = cIdx; }
      const alpha = pLife[i] * pInvMax[i];
      ctx.globalAlpha = alpha > 1 ? 1 : alpha < 0 ? 0 : alpha;
      const s = pSize[i];
      ctx.fillRect(pX[i] - s * 0.5, pY[i] - s * 0.5, s, s);
    }
    ctx.globalAlpha = 1;
  }

  function drawCallouts() {
    let anyActive = false;
    for (let i = 0; i < MAX_CALLOUTS; i++) { if (callouts[i].active) { anyActive = true; break; } }
    if (!anyActive) return;

    ctx.font = activeSkin.pixelated
      ? '800 18px "Courier New", ui-monospace, monospace'
      : '800 18px "Segoe UI", system-ui, Roboto, sans-serif';
    ctx.textAlign = 'center'; ctx.textBaseline = 'middle'; ctx.lineJoin = 'round'; ctx.lineWidth = 4;

    for (let i = 0; i < MAX_CALLOUTS; i++) {
      const c = callouts[i];
      if (!c.active) continue;
      ctx.globalAlpha = clamp((c.life / c.maxLife) * 1.4, 0, 1);
      ctx.strokeStyle = activeSkin.calloutStroke; ctx.strokeText(c.text, c.x, c.y);
      ctx.fillStyle = c.color; ctx.fillText(c.text, c.x, c.y);
    }
    ctx.globalAlpha = 1;
  }

  function drawCountdown() {
    const n = Math.ceil(game.countdown);
    if (n <= 0 || n > 3) return;
    const digitSprite = activeSprites.digits[n];
    if (!digitSprite) return;

    const frac = game.countdown - Math.floor(game.countdown);
    const drawSize = COUNTDOWN_SPRITE_SIZE * (0.8 + frac * 0.55);
    ctx.globalAlpha = clamp(frac * 1.4, 0, 1);
    ctx.drawImage(digitSprite, W / 2 - drawSize * 0.5, H / 2 - drawSize * 0.5, drawSize, drawSize);
    ctx.globalAlpha = 1;

    ctx.font = activeSkin.pixelated
      ? '700 16px "Courier New", ui-monospace, monospace'
      : '600 16px "Segoe UI", system-ui, Roboto, sans-serif';
    ctx.textAlign = 'center'; ctx.textBaseline = 'alphabetic'; ctx.fillStyle = activeSkin.serveText;
    const serveMsg = game.mode === MODES.TWO_P
      ? (game.serveDir < 0 ? 'SAQUE HACIA J1' : 'SAQUE HACIA J2')
      : (game.serveDir < 0 ? 'SAQUE HACIA TI' : 'SAQUE HACIA LA IA');
    ctx.fillText(serveMsg, W / 2, H / 2 + 110);
  }

  function render() {
    const hasShake = game.shake > 0.1;
    if (hasShake) {
      ctx.save();
      ctx.translate(rand(-game.shake, game.shake) * 0.5, rand(-game.shake, game.shake) * 0.5);
    }

    ctx.drawImage(activeSprites.bg, -BG_PAD, -BG_PAD, W + BG_PAD * 2, H + BG_PAD * 2);
    drawCourtCombo();
    drawShields();
    drawOrb();
    drawRings();
    drawPaddle(player, activeSprites.player, activeSprites.playerFlash);
    drawPaddle(ai, activeSprites.ai, activeSprites.aiFlash);
    drawParticles();
    if (game.state !== 'gameover') drawBall();
    drawCallouts();
    if (game.state === 'countdown' || (game.state === 'paused' && game.pausedFrom === 'countdown')) drawCountdown();
    if (hasShake) ctx.restore();
  }

  // ==========================================================
  //  Bucle principal con límite estricto a 60 FPS
  // ==========================================================
  function frame(now) {
    rafId = 0;
    if (!loopActive) return;
    const elapsed = now - lastRenderTime;
    if (elapsed < FRAME_INTERVAL - FRAME_TOLERANCE) { rafId = requestAnimationFrame(frame); return; }
    const dt = Math.min(Math.max((now - lastUpdateTime) / 1000, 0), 1 / 20);
    lastUpdateTime = now;
    lastRenderTime = elapsed > FRAME_INTERVAL * 2 ? now : now - Math.max(0, elapsed - FRAME_INTERVAL);
    update(dt, now);
    if (loopActive) { render(); rafId = requestAnimationFrame(frame); }
  }

  // ==========================================================
  //  Botón Atrás Android
  // ==========================================================
  function handleSystemBack() {
    if (game.state === 'playing' || game.state === 'countdown' || game.state === 'paused') {
      togglePause();
      return true;
    }
    if (game.state === 'orbs-guide') {
      closeOrbsGuide();
      return true;
    }
    if (game.state !== 'menu') {
      if (game.state === 'onboarding') localStorage.setItem(STORAGE_KEYS.onboarded, '1');
      goToMenu();
      return true;
    }
    const now = performance.now();
    if (now - lastBackPressMs < 2200) return false;
    lastBackPressMs = now;
    enqueueToast('SALIR', 'Tocá Atrás otra vez para cerrar', '←', 2000);
    return true;
  }
  window.__pongHandleBack = handleSystemBack;

  // ==========================================================
  //  Entrada multitáctil (2J), táctil (1J), ratón y teclado
  // ==========================================================
  window.addEventListener('keydown', (e) => {
    const isTwoP = game.mode === MODES.TWO_P;
    if (e.code === 'KeyW') { controls[0].up = true; e.preventDefault(); }
    else if (e.code === 'KeyS') { controls[0].down = true; e.preventDefault(); }
    else if (e.code === 'KeyD') { e.preventDefault(); if (!e.repeat) triggerForwardLunge(player); }
    else if (e.code === 'ArrowUp') { (isTwoP ? controls[1] : controls[0]).up = true; e.preventDefault(); }
    else if (e.code === 'ArrowDown') { (isTwoP ? controls[1] : controls[0]).down = true; e.preventDefault(); }
    else if (e.code === 'ArrowRight' && !isTwoP) { e.preventDefault(); if (!e.repeat) triggerForwardLunge(player); }
    else if (e.code === 'ArrowLeft' && isTwoP) { e.preventDefault(); if (!e.repeat) triggerForwardLunge(ai); }
    else if (e.code === 'Space' || e.code === 'KeyP' || e.code === 'Escape') {
      e.preventDefault();
      if (!e.repeat) {
        if (game.state === 'orbs-guide') closeOrbsGuide();
        else if (game.state !== 'playing' && game.state !== 'countdown' && game.state !== 'paused' && game.state !== 'menu') goToMenu();
        else togglePause();
      }
    } else if (e.code === 'KeyR' && !e.repeat) {
      if (game.state === 'paused' || game.state === 'gameover') { e.preventDefault(); Sound.click(); startMatch(); }
    } else if (e.code === 'KeyM' && !e.repeat) { toggleSfxMute(); }
    else if (e.code === 'KeyN' && !e.repeat) { toggleMusicMute(); }
    else if (e.code === 'Enter' && !e.repeat) {
      if (game.state === 'onboarding') { e.preventDefault(); localStorage.setItem(STORAGE_KEYS.onboarded, '1'); goToMenu(); }
      else if (game.state === 'menu') { e.preventDefault(); openTournamentIntermission(false, null); }
      else if (game.state === 'intermission') { e.preventDefault(); startMatch(MODES.TOURNAMENT); }
      else if (game.state === 'quickplay') { e.preventDefault(); startMatch(MODES.VS_AI); }
      else if (game.state === 'setup-2p') { e.preventDefault(); startMatch(MODES.TWO_P); }
      else if (game.state === 'setup-survival') { e.preventDefault(); startMatch(MODES.SURVIVAL); }
      else if (game.state === 'gameover') {
        e.preventDefault();
        if (game.mode === MODES.TOURNAMENT && game.tournamentChampionRun) startNewTournament();
        else startMatch();
      }
    }
  });

  window.addEventListener('keyup', (e) => {
    if (e.code === 'KeyW') controls[0].up = false;
    else if (e.code === 'KeyS') controls[0].down = false;
    else if (e.code === 'ArrowUp') { controls[0].up = false; controls[1].up = false; }
    else if (e.code === 'ArrowDown') { controls[0].down = false; controls[1].down = false; }
  });

  function clientToField(clientX, clientY) {
    if (!canvasRect.height || !canvasRect.width) refreshCanvasRect();
    const w = canvasRect.width || W, h = canvasRect.height || H;
    fieldPoint.x = clamp(((clientX - canvasRect.left) / w) * W, 0, W);
    fieldPoint.y = clamp(((clientY - canvasRect.top) / h) * H, 0, H);
    return fieldPoint;
  }

  function getSplitClientX() {
    if (!canvasRect.width) refreshCanvasRect();
    return canvasRect.width ? (canvasRect.left + canvasRect.width * 0.5) : (window.innerWidth * 0.5);
  }

  function hasTouchInList(touchList, touchId) {
    if (touchId === null) return false;
    for (let i = 0; i < touchList.length; i++) if (touchList[i].identifier === touchId) return true;
    return false;
  }

  function beginPointerGesture(side, clientX, clientY, touchId) {
    const ctrl = controls[side];
    const pt = clientToField(clientX, clientY);
    ctrl.touchId = touchId; ctrl.pointerY = pt.y; ctrl.pointerActive = true;
    ctrl.lastX = pt.x; ctrl.lastY = pt.y; ctrl.anchorX = pt.x; ctrl.lastTime = performance.now();
    ctrl.swipeDistY = 0; ctrl.swipeSignY = 0; ctrl.smoothVy = 0; ctrl.smoothVxForward = 0;
  }

  function updatePointerGesture(side, clientX, clientY) {
    const ctrl = controls[side];
    const paddle = side === 0 ? player : ai;
    const dir = side === 0 ? 1 : -1;
    const now = performance.now();
    const pt = clientToField(clientX, clientY);
    if (!ctrl.lastTime) { beginPointerGesture(side, clientX, clientY, ctrl.touchId); return; }

    const dtSec = clamp((now - ctrl.lastTime) / 1000, 0.004, 0.1);
    const dx = pt.x - ctrl.lastX, dy = pt.y - ctrl.lastY;
    ctrl.pointerY = pt.y; ctrl.pointerActive = true;

    const dxForward = dx * dir;
    ctrl.smoothVxForward = ctrl.smoothVxForward * 0.42 + (dxForward / dtSec) * 0.58;
    if ((pt.x - ctrl.anchorX) * dir < 0) ctrl.anchorX = pt.x;
    const forwardDisp = (pt.x - ctrl.anchorX) * dir;
    if (forwardDisp > 4) paddle.lungeTarget = Math.max(paddle.lungeTarget, clamp(forwardDisp * 0.55, 0, MAX_LUNGE_X));
    if (ctrl.smoothVxForward >= SMASH_FORWARD_SPEED || (forwardDisp >= SMASH_FORWARD_DISP && dxForward > 0.5)) {
      paddle.smashForwardTimer = SMASH_FORWARD_WINDOW;
      paddle.lungeTarget = Math.max(paddle.lungeTarget, MAX_LUNGE_X * 0.88);
    }

    ctrl.smoothVy = ctrl.smoothVy * 0.4 + (dy / dtSec) * 0.6;
    const signY = dy > 0 ? 1 : dy < 0 ? -1 : 0;
    if (signY !== 0) {
      if (signY === ctrl.swipeSignY) ctrl.swipeDistY += Math.abs(dy);
      else if (Math.abs(dy) > 2) { ctrl.swipeSignY = signY; ctrl.swipeDistY = Math.abs(dy); }
    }
    if (Math.abs(ctrl.smoothVy) >= SMASH_SWIPE_SPEED && ctrl.swipeDistY >= SMASH_SWIPE_DIST) {
      paddle.smashSwipeTimer = SMASH_SWIPE_WINDOW;
      paddle.smashSwipeDir = ctrl.smoothVy > 0 ? 1 : -1;
    }

    ctrl.lastX = pt.x; ctrl.lastY = pt.y; ctrl.lastTime = now;
  }

  function handleTouchStart(e) {
    lastTouchTimestamp = performance.now(); unlockAudio();
    if (!e.changedTouches.length) return;
    if (game.state !== 'playing' && game.state !== 'countdown') return;
    if (e.target.closest('button, .overlay.visible')) return;

    let handled = false;
    if (game.mode === MODES.TWO_P) {
      const splitX = getSplitClientX();
      for (let s = 0; s < 2; s++) if (controls[s].touchId !== null && !hasTouchInList(e.touches, controls[s].touchId)) controls[s].touchId = null;
      for (let i = 0; i < e.changedTouches.length; i++) {
        const touch = e.changedTouches[i];
        const side = touch.clientX < splitX ? 0 : 1;
        if (controls[side].touchId === null) { beginPointerGesture(side, touch.clientX, touch.clientY, touch.identifier); handled = true; }
      }
    } else {
      if (controls[0].touchId !== null && !hasTouchInList(e.touches, controls[0].touchId)) controls[0].touchId = null;
      if (controls[0].touchId === null) {
        const touch = e.changedTouches[0];
        beginPointerGesture(0, touch.clientX, touch.clientY, touch.identifier);
        handled = true;
      }
    }
    if (handled || controls[0].touchId !== null || controls[1].touchId !== null) e.preventDefault();
  }

  function handleTouchMove(e) {
    lastTouchTimestamp = performance.now();
    if (!e.changedTouches.length) return;
    if (game.state !== 'playing' && game.state !== 'countdown') return;

    let handled = false;
    if (game.mode === MODES.TWO_P) {
      for (let i = 0; i < e.changedTouches.length; i++) {
        const touch = e.changedTouches[i];
        if (touch.identifier === controls[0].touchId) { updatePointerGesture(0, touch.clientX, touch.clientY); handled = true; }
        else if (touch.identifier === controls[1].touchId) { updatePointerGesture(1, touch.clientX, touch.clientY); handled = true; }
      }
    } else if (controls[0].touchId !== null) {
      for (let i = 0; i < e.changedTouches.length; i++) {
        const touch = e.changedTouches[i];
        if (touch.identifier === controls[0].touchId) { updatePointerGesture(0, touch.clientX, touch.clientY); handled = true; break; }
      }
    }
    if (handled || controls[0].touchId !== null || controls[1].touchId !== null) e.preventDefault();
  }

  function handleTouchEnd(e) {
    lastTouchTimestamp = performance.now();
    if (!e.changedTouches.length) return;
    const splitX = game.mode === MODES.TWO_P ? getSplitClientX() : 0;

    for (let i = 0; i < e.changedTouches.length; i++) {
      const endedId = e.changedTouches[i].identifier;
      for (let side = 0; side < (game.mode === MODES.TWO_P ? 2 : 1); side++) {
        if (controls[side].touchId !== endedId) continue;
        controls[side].touchId = null; controls[side].smoothVy = 0;
        controls[side].smoothVxForward = 0; controls[side].swipeDistY = 0; controls[side].swipeSignY = 0;
        const otherTouchId = controls[1 - side].touchId;
        for (let j = 0; j < e.touches.length; j++) {
          const cand = e.touches[j];
          if (cand.identifier === otherTouchId) continue;
          if (game.mode === MODES.TWO_P && (cand.clientX < splitX ? 0 : 1) !== side) continue;
          beginPointerGesture(side, cand.clientX, cand.clientY, cand.identifier);
          break;
        }
      }
    }
  }

  canvas.addEventListener('mousemove', (e) => {
    if (performance.now() - lastTouchTimestamp < 600) return;
    if (game.state !== 'playing' && game.state !== 'countdown') return;
    if (game.mode === MODES.TWO_P) updatePointerGesture(e.clientX < getSplitClientX() ? 0 : 1, e.clientX, e.clientY);
    else updatePointerGesture(0, e.clientX, e.clientY);
  });

  appEl.addEventListener('touchstart', handleTouchStart, { passive: false });
  appEl.addEventListener('touchmove', handleTouchMove, { passive: false });
  window.addEventListener('touchend', handleTouchEnd, { passive: true });
  window.addEventListener('touchcancel', handleTouchEnd, { passive: true });

  function handleAppSuspend() {
    controls[0].up = controls[0].down = false;
    controls[1].up = controls[1].down = false;
    clearActiveTouches();
    Music.stop();
    if (game.state === 'playing' || game.state === 'countdown') togglePause();
    else stopLoop();
  }

  window.addEventListener('blur', handleAppSuspend);
  document.addEventListener('visibilitychange', () => {
    if (document.hidden) { handleAppSuspend(); AudioBus.suspend(); }
    else {
      refreshCanvasRect(); AudioBus.resume();
      if (shouldRunLoop()) startLoop();
      else { Music.syncPlayback(); render(); }
    }
  });

  // ==========================================================
  //  Eventos de botones
  // ==========================================================
  document.getElementById('tournament-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); openTournamentIntermission(false, null); });
  document.getElementById('quickplay-open-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); openQuickPlayMenu(); });
  document.getElementById('two-player-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); openSetup2PMenu(); });
  document.getElementById('survival-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); openSetupSurvivalMenu(); });
  document.getElementById('missions-open-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); openMissionsMenu(); });
  document.getElementById('skins-open-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); openSkinsMenu(); });
  document.getElementById('trophies-open-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); openTrophiesMenu(); });
  document.getElementById('settings-open-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); openSettingsMenu(); });

  document.getElementById('onboarding-close-btn').addEventListener('click', () => {
    unlockAudio(); Sound.click(); localStorage.setItem(STORAGE_KEYS.onboarded, '1'); goToMenu();
  });

  el.diffBtns.forEach((b) => b.addEventListener('click', () => { unlockAudio(); setDifficulty(b.dataset.diff); Sound.click(); }));

  // Toggle de Orbes independiente por modo de juego
  el.modeOrbsToggles.forEach((btn) => btn.addEventListener('click', () => {
    unlockAudio();
    const m = btn.dataset.orbsMode;
    if (m && Object.prototype.hasOwnProperty.call(settings.powerUpsByMode, m)) {
      settings.powerUpsByMode[m] = !settings.powerUpsByMode[m];
      saveSettings();
      syncModeOrbsToggles();
      Sound.click();
    }
  }));

  // Botón [!] Guía de Orbes al lado de cada toggle de Orbes
  el.orbsInfoBtns.forEach((btn) => btn.addEventListener('click', () => {
    unlockAudio(); Sound.click(); openOrbsGuide(game.state);
  }));
  document.getElementById('orbs-guide-back-btn').addEventListener('click', () => {
    unlockAudio(); Sound.click(); closeOrbsGuide();
  });

  document.getElementById('quickplay-start-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); startMatch(MODES.VS_AI); });
  document.getElementById('quickplay-back-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); goToMenu(); });

  document.getElementById('setup-2p-start-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); startMatch(MODES.TWO_P); });
  document.getElementById('setup-2p-back-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); goToMenu(); });

  document.getElementById('setup-survival-start-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); startMatch(MODES.SURVIVAL); });
  document.getElementById('setup-survival-back-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); goToMenu(); });

  document.getElementById('missions-back-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); goToMenu(); });
  if (el.missionsClaimBonusBtn) el.missionsClaimBonusBtn.addEventListener('click', () => { unlockAudio(); claimDailyBonus(); });

  if (el.tabArenas) el.tabArenas.addEventListener('click', () => { unlockAudio(); Sound.click(); setShopTab('arenas'); });
  if (el.tabTrails) el.tabTrails.addEventListener('click', () => { unlockAudio(); Sound.click(); setShopTab('trails'); });

  document.getElementById('skins-back-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); goToMenu(); });
  document.getElementById('trophies-back-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); goToMenu(); });
  document.getElementById('settings-back-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); goToMenu(); });

  if (el.setMusicBtn) el.setMusicBtn.addEventListener('click', () => { toggleMusicMute(); renderSettingsPanel(); });
  if (el.setSfxBtn) el.setSfxBtn.addEventListener('click', () => { toggleSfxMute(); renderSettingsPanel(); });
  if (el.setHapticsBtn) {
    el.setHapticsBtn.addEventListener('click', () => {
      unlockAudio(); settings.haptics = !settings.haptics; saveSettings(); renderSettingsPanel();
      if (settings.haptics) triggerHaptic(25); Sound.click();
    });
  }
  document.getElementById('set-orbs-guide-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); openOrbsGuide('settings'); });
  document.getElementById('open-tutorial-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); openOnboarding(); });

  if (el.resetProgressBtn) {
    el.resetProgressBtn.addEventListener('click', () => {
      unlockAudio();
      if (!resetConfirmArmed) {
        resetConfirmArmed = true;
        el.resetProgressBtn.textContent = '¿SEGURO? TOCÁ DE NUEVO';
        Sound.wall();
        return;
      }
      resetConfirmArmed = false;
      Object.values(STORAGE_KEYS).forEach((k) => localStorage.removeItem(k));
      localStorage.setItem(STORAGE_KEYS.onboarded, '1');
      unlockedSkins.clear(); unlockedSkins.add('neon');
      unlockedTrails.clear(); unlockedTrails.add('classic');
      unlockedTrophies.clear();
      equippedSkin = 'neon'; equippedTrail = 'classic'; tournamentUseEquippedSkin = false;
      tournament.currentRound = 0; tournament.completedRounds = [false, false, false, false]; tournament.tournamentsWon = 0;
      records.tournamentsWon = 0; records.currentWinStreak = 0; records.bestWinStreak = 0;
      records.maxRally = 0; records.totalSuperShots = 0; records.totalSmashes = 0; records.totalOrbs = 0;
      profile.coins = 0; profile.xp = 0; profile.level = 1; profile.dailyStreak = 0; profile.lastCompletedDay = '';
      settings.haptics = true;
      settings.powerUpsByMode = { tournament: true, 'vs-ai': true, '2p': true, survival: false };
      game.survivalBest = 0;
      daily = loadDailyState();
      Sound.click();
      enqueueToast('PROGRESO REINICIADO', 'Todo volvió a cero', '↺', 2400);
      goToMenu();
    });
  }

  el.tournamentSkinToggle.addEventListener('click', () => {
    unlockAudio();
    tournamentUseEquippedSkin = !tournamentUseEquippedSkin;
    localStorage.setItem(STORAGE_KEYS.tournamentUseSkin, tournamentUseEquippedSkin ? '1' : '0');
    renderSkinsGrid(); Sound.click();
  });

  el.tournamentPlayBtn.addEventListener('click', () => { unlockAudio(); Sound.click(); startMatch(MODES.TOURNAMENT); });
  el.tournamentResetBtn.addEventListener('click', () => { unlockAudio(); Sound.click(); startNewTournament(); });
  document.getElementById('tournament-menu-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); goToMenu(); });

  document.getElementById('pause-restart-btn').addEventListener('click', () => { unlockAudio(); Sound.click(); startMatch(); });
  document.getElementById('resume-btn').addEventListener('click', togglePause);
  document.getElementById('quit-btn').addEventListener('click', goToMenu);
  document.getElementById('menu-btn').addEventListener('click', goToMenu);

  el.restartBtn.addEventListener('click', () => {
    unlockAudio(); Sound.click();
    if (game.mode === MODES.TOURNAMENT && game.tournamentChampionRun) startNewTournament();
    else startMatch();
  });
  el.gameoverExtraBtn.addEventListener('click', () => {
    unlockAudio(); Sound.click();
    if (game.mode === MODES.TOURNAMENT && game.tournamentChampionRun) openSkinsMenu();
    else if (game.mode === MODES.TOURNAMENT) startNewTournament();
  });

  el.pauseBtn.addEventListener('click', (e) => { unlockAudio(); togglePause(); e.currentTarget.blur(); });

  function renderAudioButtons() {
    el.musicBtn.classList.toggle('muted', Music.muted);
    el.musicBtn.setAttribute('aria-label', Music.muted ? 'Activar música' : 'Silenciar música');
    el.musicBtn.title = Music.muted ? 'Activar música' : 'Silenciar música';
    el.sfxBtn.classList.toggle('muted', Sound.muted);
    el.sfxBtn.setAttribute('aria-label', Sound.muted ? 'Activar efectos de sonido' : 'Silenciar efectos de sonido');
    el.sfxBtn.title = Sound.muted ? 'Activar efectos (SFX)' : 'Silenciar efectos (SFX)';
  }

  function toggleMusicMute() { AudioBus.init(); Music.setMuted(!Music.muted); renderAudioButtons(); if (!Sound.muted) Sound.click(); }
  function toggleSfxMute() { AudioBus.init(); Sound.setMuted(!Sound.muted); renderAudioButtons(); if (!Sound.muted) Sound.click(); }

  el.musicBtn.addEventListener('click', (e) => { toggleMusicMute(); e.currentTarget.blur(); });
  el.sfxBtn.addEventListener('click', (e) => { toggleSfxMute(); e.currentTarget.blur(); });
  document.querySelectorAll('button').forEach((b) => b.addEventListener('mouseup', () => b.blur()));

  window.addEventListener('resize', resizeCanvas);
  window.addEventListener('orientationchange', () => { resizeCanvas(); setTimeout(resizeCanvas, 150); });
  if (window.visualViewport) window.visualViewport.addEventListener('resize', resizeCanvas);
  if (typeof ResizeObserver !== 'undefined') new ResizeObserver(resizeCanvas).observe(stageEl);

  // ==========================================================
  //  Inicio
  // ==========================================================
  const savedDiff = localStorage.getItem(STORAGE_KEYS.difficulty);
  setDifficulty(DIFFICULTY[savedDiff] ? savedDiff : 'normal');
  checkTrophies(false);
  applySkin(equippedSkin);
  renderAudioButtons();
  updatePauseBtn();
  updateMenuUI();
  resetPaddles();
  resetBall(false);
  resizeCanvas();

  if (localStorage.getItem(STORAGE_KEYS.onboarded) !== '1') openOnboarding();
  else renderStatic();

  window.__pong = {
    game, tournament, records, profile, daily, settings,
    ball, orb, player, ai, controls,
    DIFFICULTY, MODES, SKINS, TRAILS, ORB_TYPES, TOURNAMENT_ROUNDS, TROPHIES, MISSION_POOL, MUSIC_TRACKS,
    Music, Sound, AudioBus,
    handleSystemBack,
    areOrbsEnabledForMode,
    getActiveSkin: () => activeSkinId,
    getUnlockedSkins: () => Array.from(unlockedSkins),
    getEquippedSkin: () => equippedSkin,
    getUnlockedTrails: () => Array.from(unlockedTrails),
    getEquippedTrail: () => equippedTrail,
    getUnlockedTrophies: () => Array.from(unlockedTrophies),
    claimDailyBonus,
  };
})();

// Local, private, per-user store for Love Continuation.
// Private data (journal, prompts, recovery, check-ins) never leaves the device
// and is never written to the public feed.

export type JournalEntry = {
  id: string;
  body: string;
  mood: string;
  createdAt: string;
};

export type PromptAnswer = {
  id: string;
  date: string;
  prompt: string;
  text: string;
  updatedAt: string;
};

export type Checkin = {
  date: string;
  mood: string;
  createdAt: string;
};

export type RecoveryActivity = { id: string; label: string };

export type RecoveryCategory = {
  id: string;
  title: string;
  blurb: string;
  emoji: string;
  activities: RecoveryActivity[];
};

export type RecoveryLog = Record<string, string[]>;

export type Store = {
  journal: JournalEntry[];
  prompts: PromptAnswer[];
  checkins: Checkin[];
  recovery: RecoveryLog;
  points: number;
  celebration: string;
};

export const MOODS = ["Grateful", "Hopeful", "Calm", "Restless", "Heavy", "Numb"] as const;

// Love points awarded for sharing a post with the community.
export const LOVE_POINTS_PER_POST = 10;

export type CelebrationOption = {
  id: string;
  label: string;
  kind: "builtin" | "gif";
  url?: string;
};

// The celebration the user picks in Settings, shown on screen when a new post is made.
export const CELEBRATION_OPTIONS: CelebrationOption[] = [
  { id: "hearts", label: "Hearts burst", kind: "builtin" },
  { id: "confetti", label: "Confetti pop", kind: "builtin" },
  { id: "sparkles", label: "Sparkle shine", kind: "builtin" },
  { id: "love-rain", label: "Love rain", kind: "builtin" },
  {
    id: "gif-hearts",
    label: "GIF · floating hearts",
    kind: "gif",
    url: "https://media.giphy.com/media/26tPplGWjN0xLybiU/giphy.gif",
  },
  {
    id: "gif-celebrate",
    label: "GIF · celebrate",
    kind: "gif",
    url: "https://media.giphy.com/media/l0MYt5jPR6QX5pnqM/giphy.gif",
  },
];

export const DEFAULT_CELEBRATION = "hearts";

export function celebrationById(id: string): CelebrationOption {
  const preset = CELEBRATION_OPTIONS.find((option) => option.id === id);
  if (preset) return preset;
  if (/^https?:\/\//i.test(id)) {
    return { id, label: "Custom GIF", kind: "gif", url: id };
  }
  return CELEBRATION_OPTIONS[0]!;
}

export const ENCOURAGEMENTS: string[] = [
  "You are allowed to move forward without guilt.",
  "Healing is not linear, and that is okay.",
  "Your heart is still whole, even when it aches.",
  "Small steps today become quiet strength tomorrow.",
  "You are worthy of the love you keep giving away.",
  "Feelings are visitors. Let them come and go.",
  "You do not have to be over it to be okay.",
  "Rest is part of the recovery, not a break from it.",
  "Your story did not end. It changed direction.",
  "Be as gentle with yourself as you are with others.",
  "The love you gave was never wasted — it shaped you.",
  "One kind thought about yourself counts as progress.",
  "You are rebuilding, not falling apart.",
  "Today, choose yourself without apology.",
];

export const PROMPTS: string[] = [
  "What is one thing you miss, and what did it teach you?",
  "Describe a moment today when you felt even a little peace.",
  "What would you say to the version of you who was hurting most?",
  "Name three things you are grateful for right now.",
  "What does 'moving on' mean to you — and is that even the goal?",
  "Who or what made you feel safe this week?",
  "What is one boundary you want to hold this month?",
  "Write a kind letter to yourself, in one paragraph.",
  "What are you ready to let go of, even a little?",
  "What small joy did you notice today?",
  "How have you grown since this chapter began?",
  "What do you want your next chapter to feel like?",
  "What is one thing you are proud of about how you love?",
  "Where do you feel the first signs of healing?",
];

export const RECOVERY_CATEGORIES: RecoveryCategory[] = [
  {
    id: "letting-go",
    title: "Letting Go",
    blurb: "Gentle rituals to loosen the grip of the past.",
    emoji: "🍃",
    activities: [
      { id: "lg1", label: "Write an unsent goodbye letter" },
      { id: "lg2", label: "Delete or archive one lingering thread" },
      { id: "lg3", label: "Do a 5-minute breathing reset" },
      { id: "lg4", label: "Name one thing you are releasing today" },
    ],
  },
  {
    id: "self-love",
    title: "Self-Love",
    blurb: "Rebuild the relationship you have with yourself.",
    emoji: "💗",
    activities: [
      { id: "sl1", label: "Say one kind thing to yourself out loud" },
      { id: "sl2", label: "Do something purely for your own joy" },
      { id: "sl3", label: "Write down three strengths you have" },
      { id: "sl4", label: "Move your body for 10 minutes" },
    ],
  },
  {
    id: "gratitude",
    title: "Gratitude",
    blurb: "Notice what is still good, even now.",
    emoji: "🌷",
    activities: [
      { id: "gr1", label: "List three small good things from today" },
      { id: "gr2", label: "Thank one person who showed up for you" },
      { id: "gr3", label: "Notice one beautiful thing around you" },
      { id: "gr4", label: "Write one thing your past self would be proud of" },
    ],
  },
  {
    id: "boundaries",
    title: "Boundaries",
    blurb: "Protect your peace with small, firm choices.",
    emoji: "🌿",
    activities: [
      { id: "bd1", label: "Mute or pause one draining contact" },
      { id: "bd2", label: "Say no to one thing you do not want" },
      { id: "bd3", label: "Set a phone-free hour for yourself" },
      { id: "bd4", label: "Write down one line you will not cross" },
    ],
  },
  {
    id: "connection",
    title: "Connection",
    blurb: "Reach toward people who feel like sunlight.",
    emoji: "🤝",
    activities: [
      { id: "cn1", label: "Message a friend you miss" },
      { id: "cn2", label: "Plan a low-pressure hangout" },
      { id: "cn3", label: "Ask someone how they really are" },
      { id: "cn4", label: "Spend time with someone who feels safe" },
    ],
  },
  {
    id: "rituals",
    title: "Healing Rituals",
    blurb: "Tiny practices that tell your body it is safe.",
    emoji: "🕯️",
    activities: [
      { id: "rt1", label: "Morning pages for 5 minutes" },
      { id: "rt2", label: "A slow, screen-free evening" },
      { id: "rt3", label: "Tidy one small corner of your space" },
      { id: "rt4", label: "Step outside and just breathe" },
    ],
  },
  {
    id: "new-beginnings",
    title: "New Beginnings",
    blurb: "Look forward, softly and on your own terms.",
    emoji: "🌅",
    activities: [
      { id: "nb1", label: "Write one hope for the next month" },
      { id: "nb2", label: "Try one thing you have never done" },
      { id: "nb3", label: "Update your profile with who you are now" },
      { id: "nb4", label: "Pick a word for this new chapter" },
    ],
  },
];

export function emptyStore(): Store {
  return {
    journal: [],
    prompts: [],
    checkins: [],
    recovery: {},
    points: 0,
    celebration: DEFAULT_CELEBRATION,
  };
}

export const EMPTY_STORE: Store = emptyStore();

export function uid(): string {
  return Math.random().toString(36).slice(2, 10) + Date.now().toString(36);
}

export function todayKey(d: Date = new Date()): string {
  const local = new Date(d.getTime() - d.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 10);
}

function dayOfYear(d: Date): number {
  const start = Date.UTC(d.getUTCFullYear(), 0, 0);
  const now = Date.UTC(d.getUTCFullYear(), d.getUTCMonth(), d.getUTCDate());
  return Math.floor((now - start) / 86400000);
}

export function encouragementFor(d: Date = new Date()): string {
  return ENCOURAGEMENTS[dayOfYear(d) % ENCOURAGEMENTS.length] ?? ENCOURAGEMENTS[0] ?? "";
}

export function promptFor(d: Date = new Date()): string {
  return PROMPTS[dayOfYear(d) % PROMPTS.length] ?? PROMPTS[0] ?? "";
}

export function allActivityIds(): string[] {
  return RECOVERY_CATEGORIES.flatMap((c) => c.activities.map((a) => a.id));
}

function keyFor(userId: string): string {
  return `love-continuation:${userId}`;
}

export function loadStore(userId: string): Store {
  if (typeof window === "undefined") return emptyStore();
  try {
    const raw = window.localStorage.getItem(keyFor(userId));
    if (!raw) return emptyStore();
    const parsed = JSON.parse(raw) as Partial<Store>;
    return {
      journal: Array.isArray(parsed.journal) ? parsed.journal : [],
      prompts: Array.isArray(parsed.prompts) ? parsed.prompts : [],
      checkins: Array.isArray(parsed.checkins) ? parsed.checkins : [],
      recovery:
        parsed.recovery && typeof parsed.recovery === "object" ? (parsed.recovery as RecoveryLog) : {},
      points: typeof parsed.points === "number" ? parsed.points : 0,
      celebration:
        typeof parsed.celebration === "string" ? parsed.celebration : DEFAULT_CELEBRATION,
    };
  } catch {
    return emptyStore();
  }
}

export function saveStore(userId: string, value: Store): void {
  if (typeof window === "undefined") return;
  try {
    window.localStorage.setItem(keyFor(userId), JSON.stringify(value));
  } catch {
    /* storage unavailable — keep working in memory */
  }
}

export function clearStore(userId: string): void {
  if (typeof window === "undefined") return;
  try {
    window.localStorage.removeItem(keyFor(userId));
  } catch {
    /* ignore */
  }
}

export function computeStreak(dates: string[]): number {
  const set = new Set(dates);
  let streak = 0;
  const cursor = new Date();
  for (let i = 0; i < 400; i += 1) {
    const key = todayKey(cursor);
    if (set.has(key)) {
      streak += 1;
      cursor.setDate(cursor.getDate() - 1);
    } else if (i === 0) {
      cursor.setDate(cursor.getDate() - 1);
    } else {
      break;
    }
  }
  return streak;
}

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  BookOpen,
  ChevronLeft,
  Compass,
  Gift,
  Heart,
  Home,
  LogOut,
  PenLine,
  Play,
  Plus,
  Search,
  Settings,
  ShieldCheck,
  Sparkles,
  Trash2,
  User as UserIcon,
  Wind,
} from "lucide-react";

import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Progress } from "@/components/ui/progress";
import { Textarea } from "@/components/ui/textarea";
import { useAuth } from "@/lib/use-auth";
import {
  CELEBRATION_OPTIONS,
  ENCOURAGEMENTS,
  LOVE_POINTS_PER_POST,
  MOODS,
  RECOVERY_CATEGORIES,
  allActivityIds,
  celebrationById,
  clearStore,
  computeStreak,
  emptyStore,
  encouragementFor,
  loadStore,
  promptFor,
  saveStore,
  todayKey,
  uid,
  type CelebrationOption,
  type JournalEntry,
  type Store,
} from "@/lib/love-store";
import { supabase } from "@/integrations/supabase/client";

// eslint-disable-next-line @typescript-eslint/no-explicit-any
const db = supabase as any;

type Tab = "home" | "discover" | "create" | "journey" | "profile";
type View = Tab | "journal" | "prompts" | "recovery" | "settings";

type Post = {
  id: string;
  user_id: string;
  content: string;
  created_at: string;
  author?: string | null;
  likeCount: number;
  liked: boolean;
};

const TAB_ITEMS: { id: Tab; label: string; icon: typeof Home }[] = [
  { id: "home", label: "Home", icon: Home },
  { id: "discover", label: "Discover", icon: Compass },
  { id: "create", label: "Create", icon: Plus },
  { id: "journey", label: "Love Journey", icon: Sparkles },
  { id: "profile", label: "Profile", icon: UserIcon },
];

function greeting(): string {
  const hour = new Date().getHours();
  if (hour < 12) return "Good morning";
  if (hour < 18) return "Good afternoon";
  return "Good evening";
}

function formatDate(iso: string): string {
  const date = new Date(iso);
  return date.toLocaleDateString(undefined, { month: "short", day: "numeric" });
}

export default function LoveApp() {
  const auth = useAuth();
  const [view, setView] = useState<View>("home");
  const [model, setModel] = useState<Store>(emptyStore);

  useEffect(() => {
    if (!auth.userId) {
      setModel(emptyStore());
      return;
    }
    setModel(loadStore(auth.userId));
  }, [auth.userId]);

  const update = useCallback(
    (next: Store) => {
      setModel(next);
      if (auth.userId) saveStore(auth.userId, next);
    },
    [auth.userId],
  );

  const [celebrating, setCelebrating] = useState(false);
  const celebrateTimer = useRef<number | null>(null);

  const celebrate = useCallback(() => {
    if (celebrateTimer.current) window.clearTimeout(celebrateTimer.current);
    setCelebrating(false);
    window.setTimeout(() => setCelebrating(true), 20);
    celebrateTimer.current = window.setTimeout(() => setCelebrating(false), 3200);
  }, []);

  useEffect(
    () => () => {
      if (celebrateTimer.current) window.clearTimeout(celebrateTimer.current);
    },
    [],
  );

  // Award love points and play the chosen celebration whenever a new post is made.
  const handlePosted = useCallback(() => {
    update({ ...model, points: (model.points || 0) + LOVE_POINTS_PER_POST });
    celebrate();
    setView("discover");
  }, [model, update, celebrate]);

  const stats = useMemo(() => {
    const activityDates = Object.values(model.recovery).flat();
    const dates = [
      ...model.journal.map((entry) => entry.createdAt.slice(0, 10)),
      ...model.prompts.map((answer) => answer.date),
      ...model.checkins.map((checkin) => checkin.date),
      ...activityDates.map((date) => date.slice(0, 10)),
    ];
    const completedActivities = new Set(Object.keys(model.recovery)).size;
    return {
      journalCount: model.journal.length,
      promptCount: model.prompts.length,
      checkinCount: model.checkins.length,
      activityCount: completedActivities,
      totalActivities: allActivityIds().length,
      streak: computeStreak(dates),
      points: model.points || 0,
      promptToday: model.prompts.find((answer) => answer.date === todayKey()) ?? null,
      checkinToday: model.checkins.find((checkin) => checkin.date === todayKey()) ?? null,
    };
  }, [model]);

  if (auth.loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-background">
        <div className="flex items-center gap-3 text-muted-foreground">
          <Heart className="h-5 w-5 animate-pulse text-primary" />
          <span>Opening Love Continuation…</span>
        </div>
      </div>
    );
  }

  if (!auth.userId) {
    return <AuthPanel />;
  }

  const activeTab: Tab =
    view === "journal" || view === "prompts" || view === "recovery"
      ? "home"
      : view === "settings"
        ? "profile"
        : view;

  return (
    <div className="min-h-screen bg-gradient-to-b from-rose-50 via-background to-violet-50 pb-24">
      <header className="sticky top-0 z-20 border-b border-border/60 bg-background/80 backdrop-blur">
        <div className="mx-auto flex max-w-2xl items-center justify-between px-4 py-3">
          <div className="flex items-center gap-2">
            <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-rose-400 to-violet-400 text-white shadow-sm">
              <Heart className="h-5 w-5" />
            </span>
            <div className="leading-tight">
              <p className="text-sm font-semibold tracking-tight">LOVE CONTINUATION</p>
              <p className="text-xs text-muted-foreground">Healing, one gentle step at a time</p>
            </div>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-2xl px-4 py-5">
        {view === "home" && (
          <HomeView
            name={auth.profile?.display_name || auth.profile?.username || auth.email || "friend"}
            stats={stats}
            onOpen={(next) => setView(next)}
            onCheckin={(mood) => {
              const filtered = model.checkins.filter((checkin) => checkin.date !== todayKey());
              update({
                ...model,
                checkins: [...filtered, { date: todayKey(), mood, createdAt: new Date().toISOString() }],
              });
            }}
          />
        )}

        {view === "discover" && <DiscoverView userId={auth.userId} onGoCreate={() => setView("create")} />}

        {view === "create" && <CreateView userId={auth.userId} onPosted={handlePosted} />}

        {view === "journey" && <JourneyView stats={stats} model={model} />}

        {view === "journal" && (
          <JournalView
            entries={model.journal}
            onChange={(journal) => update({ ...model, journal })}
          />
        )}

        {view === "prompts" && (
          <PromptsView answers={model.prompts} onChange={(prompts) => update({ ...model, prompts })} />
        )}

        {view === "recovery" && (
          <RecoveryView recovery={model.recovery} onChange={(recovery) => update({ ...model, recovery })} />
        )}

        {view === "profile" && (
          <ProfileView
            email={auth.email}
            profile={auth.profile}
            stats={stats}
            onSaved={() => auth.refreshProfile()}
            onOpenSettings={() => setView("settings")}
            onDeleted={() => {
              if (auth.userId) clearStore(auth.userId);
            }}
          />
        )}

        {view === "settings" && (
          <SettingsView
            celebration={model.celebration}
            onChange={(celebration) => update({ ...model, celebration })}
            onPreview={celebrate}
            onBack={() => setView("profile")}
          />
        )}
      </main>

      <nav className="fixed inset-x-0 bottom-0 z-30 border-t border-border/60 bg-background/90 backdrop-blur">
        <div className="mx-auto flex max-w-2xl items-stretch justify-between px-2 py-1">
          {TAB_ITEMS.map((item) => {
            const Icon = item.icon;
            const active = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setView(item.id)}
                className={
                  "flex flex-1 flex-col items-center gap-0.5 rounded-lg px-1 py-2 text-[11px] transition-colors " +
                  (active ? "text-primary" : "text-muted-foreground hover:text-foreground")
                }
              >
                <Icon className={"h-5 w-5 " + (active ? "fill-primary/15" : "")} />
                <span>{item.label}</span>
              </button>
            );
          })}
        </div>
      </nav>

      {celebrating && <CelebrationOverlay option={celebrationById(model.celebration)} />}
    </div>
  );
}

/* ----------------------------- Auth ----------------------------- */

function AuthPanel() {
  const [mode, setMode] = useState<"signin" | "signup">("signin");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [username, setUsername] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  async function submit() {
    if (!email || !password) {
      setMessage("Enter your email and password.");
      return;
    }
    setBusy(true);
    setMessage(null);
    try {
      if (mode === "signup") {
        const { error } = await supabase.auth.signUp({
          email,
          password,
          options: {
            data: { username: username || email.split("@")[0], display_name: username || email.split("@")[0] },
          },
        });
        if (error) throw error;
        setMessage("Account created. If email confirmation is on, check your inbox, then sign in.");
      } else {
        const { error } = await supabase.auth.signInWithPassword({ email, password });
        if (error) throw error;
      }
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Something went wrong. Please try again.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-gradient-to-br from-rose-50 via-background to-violet-50 px-4 py-10">
      <Card className="w-full max-w-md border-border/60 shadow-lg">
        <CardHeader className="items-center text-center">
          <span className="mb-2 flex h-14 w-14 items-center justify-center rounded-2xl bg-gradient-to-br from-rose-400 to-violet-400 text-white shadow">
            <Heart className="h-7 w-7" />
          </span>
          <CardTitle className="text-xl">LOVE CONTINUATION</CardTitle>
          <p className="text-sm text-muted-foreground">
            A gentle space to heal, reflect, and continue — at your own pace.
          </p>
        </CardHeader>
        <CardContent className="space-y-3">
          {mode === "signup" && (
            <Input
              placeholder="Username"
              value={username}
              onChange={(event) => setUsername(event.target.value)}
            />
          )}
          <Input
            type="email"
            placeholder="Email"
            autoComplete="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
          />
          <Input
            type="password"
            placeholder="Password"
            autoComplete={mode === "signup" ? "new-password" : "current-password"}
            value={password}
            onChange={(event) => setPassword(event.target.value)}
          />
          {message && <p className="text-sm text-muted-foreground">{message}</p>}
          <Button className="w-full" disabled={busy} onClick={submit}>
            {busy ? "Please wait…" : mode === "signin" ? "Sign in" : "Create account"}
          </Button>
          <button
            type="button"
            className="w-full text-center text-sm text-muted-foreground underline-offset-4 hover:underline"
            onClick={() => {
              setMode(mode === "signin" ? "signup" : "signin");
              setMessage(null);
            }}
          >
            {mode === "signin" ? "New here? Create an account" : "Already have an account? Sign in"}
          </button>
        </CardContent>
      </Card>
    </div>
  );
}

/* ----------------------------- Home ----------------------------- */

type Stats = {
  journalCount: number;
  promptCount: number;
  checkinCount: number;
  activityCount: number;
  totalActivities: number;
  streak: number;
  points: number;
  promptToday: { text: string } | null;
  checkinToday: { mood: string } | null;
};

function HomeView({
  name,
  stats,
  onOpen,
  onCheckin,
}: {
  name: string;
  stats: Stats;
  onOpen: (view: View) => void;
  onCheckin: (mood: string) => void;
}) {
  const encouragement = useMemo(() => encouragementFor(), []);
  const prompt = useMemo(() => promptFor(), []);
  const progress = Math.round((stats.activityCount / Math.max(1, stats.totalActivities)) * 100);

  return (
    <div className="space-y-4">
      <div className="rounded-2xl bg-gradient-to-br from-rose-400 to-violet-400 p-5 text-white shadow">
        <p className="text-sm/relaxed opacity-90">{greeting()},</p>
        <h1 className="text-2xl font-semibold">{name}</h1>
        <p className="mt-2 text-sm/relaxed opacity-90">{encouragement}</p>
        <div className="mt-3 inline-flex items-center gap-1.5 rounded-full bg-white/20 px-3 py-1 text-sm font-medium">
          <Gift className="h-4 w-4" /> {stats.points} love points
        </div>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Today&apos;s love prompt</CardTitle>
        </CardHeader>
        <CardContent className="space-y-3">
          <p className="text-sm text-foreground">{prompt}</p>
          {stats.promptToday ? (
            <p className="rounded-lg bg-secondary/60 p-3 text-sm text-secondary-foreground">
              You answered this today. Keep going — every reflection counts. 💗
            </p>
          ) : (
            <Button size="sm" onClick={() => onOpen("prompts")}>
              <PenLine className="h-4 w-4" /> Answer today&apos;s prompt
            </Button>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">How are you feeling right now?</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-wrap gap-2">
          {MOODS.map((mood) => (
            <button
              key={mood}
              type="button"
              onClick={() => onCheckin(mood)}
              className={
                "rounded-full border px-3 py-1 text-sm transition-colors " +
                (stats.checkinToday?.mood === mood
                  ? "border-primary bg-primary/10 text-primary"
                  : "border-border text-muted-foreground hover:border-primary/50")
              }
            >
              {mood}
            </button>
          ))}
          {stats.checkinToday && (
            <p className="w-full text-xs text-muted-foreground">
              Checked in as “{stats.checkinToday.mood}” today.
            </p>
          )}
        </CardContent>
      </Card>

      <div className="grid grid-cols-2 gap-3">
        <QuickTile
          icon={BookOpen}
          title="Private journal"
          subtitle={`${stats.journalCount} entr${stats.journalCount === 1 ? "y" : "ies"}`}
          onClick={() => onOpen("journal")}
        />
        <QuickTile
          icon={Wind}
          title="Love recovery"
          subtitle={`${progress}% of rituals`}
          onClick={() => onOpen("recovery")}
        />
        <QuickTile
          icon={Sparkles}
          title="Love journey"
          subtitle={`${stats.streak}-day streak`}
          onClick={() => onOpen("journey")}
        />
        <QuickTile
          icon={Compass}
          title="Community"
          subtitle="Share & connect"
          onClick={() => onOpen("discover")}
        />
      </div>
    </div>
  );
}

function QuickTile({
  icon: Icon,
  title,
  subtitle,
  onClick,
}: {
  icon: typeof Home;
  title: string;
  subtitle: string;
  onClick: () => void;
}) {
  return (
    <button type="button" onClick={onClick} className="text-left">
      <Card className="h-full transition-shadow hover:shadow-md">
        <CardContent className="space-y-1 p-4">
          <Icon className="h-5 w-5 text-primary" />
          <p className="text-sm font-medium">{title}</p>
          <p className="text-xs text-muted-foreground">{subtitle}</p>
        </CardContent>
      </Card>
    </button>
  );
}

/* ----------------------------- Discover / Community ----------------------------- */

function DiscoverView({ userId, onGoCreate }: { userId: string; onGoCreate: () => void }) {
  const [posts, setPosts] = useState<Post[]>([]);
  const [status, setStatus] = useState<"loading" | "ready" | "offline">("loading");

  const load = useCallback(async () => {
    setStatus("loading");
    try {
      const { data, error } = await db
        .from("posts")
        .select("id, user_id, content, created_at")
        .order("created_at", { ascending: false })
        .limit(50);
      if (error) throw error;
      const rows = (data ?? []) as Omit<Post, "likeCount" | "liked" | "author">[];

      const likeRes = await db.from("likes").select("post_id, user_id");
      const likes = (likeRes?.data ?? []) as { post_id: string; user_id: string }[];

      setPosts(
        rows.map((row) => ({
          ...row,
          likeCount: likes.filter((like) => like.post_id === row.id).length,
          liked: likes.some((like) => like.post_id === row.id && like.user_id === userId),
        })),
      );
      setStatus("ready");
    } catch {
      setStatus("offline");
    }
  }, [userId]);

  useEffect(() => {
    void load();
  }, [load]);

  async function toggleLike(post: Post) {
    setPosts((current) =>
      current.map((item) =>
        item.id === post.id
          ? { ...item, liked: !item.liked, likeCount: item.likeCount + (item.liked ? -1 : 1) }
          : item,
      ),
    );
    try {
      if (post.liked) {
        await db.from("likes").delete().eq("post_id", post.id).eq("user_id", userId);
      } else {
        await db.from("likes").insert({ post_id: post.id, user_id: userId });
      }
    } catch {
      /* optimistic UI; ignore */
    }
  }

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-semibold">Community</h1>
          <p className="text-sm text-muted-foreground">You are not healing alone.</p>
        </div>
        <Button size="sm" onClick={onGoCreate}>
          <Plus className="h-4 w-4" /> Share
        </Button>
      </div>

      {status === "loading" && <p className="text-sm text-muted-foreground">Loading the community…</p>}
      {status === "offline" && (
        <Card>
          <CardContent className="p-4 text-sm text-muted-foreground">
            The community feed is not available yet. Your private journal, prompts, and recovery
            progress keep working offline — nothing private is ever shared here.
          </CardContent>
        </Card>
      )}
      {status === "ready" && posts.length === 0 && (
        <Card>
          <CardContent className="p-4 text-sm text-muted-foreground">
            No posts yet. Be the first to share something kind.
          </CardContent>
        </Card>
      )}

      {posts.map((post) => (
        <Card key={post.id}>
          <CardContent className="space-y-3 p-4">
            <div className="flex items-center gap-2 text-xs text-muted-foreground">
              <span className="flex h-7 w-7 items-center justify-center rounded-full bg-secondary text-secondary-foreground">
                <UserIcon className="h-4 w-4" />
              </span>
              <span>{post.user_id === userId ? "You" : "A kind soul"}</span>
              <span>·</span>
              <span>{formatDate(post.created_at)}</span>
            </div>
            <p className="whitespace-pre-wrap text-sm">{post.content}</p>
            <button
              type="button"
              onClick={() => toggleLike(post)}
              className={
                "flex items-center gap-1.5 text-sm transition-colors " +
                (post.liked ? "text-rose-500" : "text-muted-foreground hover:text-rose-500")
              }
            >
              <Heart className={"h-4 w-4 " + (post.liked ? "fill-rose-500" : "")} />
              {post.likeCount} {post.likeCount === 1 ? "heart" : "hearts"}
            </button>
          </CardContent>
        </Card>
      ))}
    </div>
  );
}

function CreateView({ userId, onPosted }: { userId: string; onPosted: () => void }) {
  const [content, setContent] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  async function share() {
    const body = content.trim();
    if (!body) {
      setMessage("Write something first.");
      return;
    }
    setBusy(true);
    setMessage(null);
    try {
      const { error } = await db.from("posts").insert({ user_id: userId, content: body });
      if (error) throw error;
      setContent("");
      onPosted();
    } catch {
      setMessage("Could not reach the community right now. Please try again in a moment.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-xl font-semibold">Share with the community</h1>
        <p className="text-sm text-muted-foreground">
          A kind word, a small win, a question. Your private journal stays private.
        </p>
        <p className="mt-1 inline-flex items-center gap-1.5 text-sm font-medium text-primary">
          <Gift className="h-4 w-4" /> Earn {LOVE_POINTS_PER_POST} love points for every post
        </p>
      </div>
      <Card>
        <CardContent className="space-y-3 p-4">
          <Textarea
            rows={6}
            placeholder="What would you like to share today?"
            value={content}
            onChange={(event) => setContent(event.target.value)}
          />
          {message && <p className="text-sm text-muted-foreground">{message}</p>}
          <div className="flex justify-end">
            <Button onClick={share} disabled={busy}>
              {busy ? "Sharing…" : "Share"}
            </Button>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}

/* ----------------------------- Journal ----------------------------- */

function JournalView({
  entries,
  onChange,
}: {
  entries: JournalEntry[];
  onChange: (entries: JournalEntry[]) => void;
}) {
  const [query, setQuery] = useState("");
  const [body, setBody] = useState("");
  const [mood, setMood] = useState<string>(MOODS[0]);

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    const sorted = [...entries].sort((a, b) => b.createdAt.localeCompare(a.createdAt));
    if (!needle) return sorted;
    return sorted.filter(
      (entry) => entry.body.toLowerCase().includes(needle) || entry.mood.toLowerCase().includes(needle),
    );
  }, [entries, query]);

  function addEntry() {
    const text = body.trim();
    if (!text) return;
    onChange([
      ...entries,
      { id: uid(), body: text, mood, createdAt: new Date().toISOString() },
    ]);
    setBody("");
    setMood(MOODS[0]);
  }

  return (
    <div className="space-y-4">
      <div>
        <h1 className="flex items-center gap-2 text-xl font-semibold">
          <ShieldCheck className="h-5 w-5 text-primary" /> Private journal
        </h1>
        <p className="text-sm text-muted-foreground">
          Only you can see this. It is never posted to the community feed.
        </p>
      </div>

      <Card>
        <CardContent className="space-y-3 p-4">
          <Textarea
            rows={4}
            placeholder="Write freely — no one else will read this."
            value={body}
            onChange={(event) => setBody(event.target.value)}
          />
          <div className="flex flex-wrap items-center gap-2">
            {MOODS.map((option) => (
              <button
                key={option}
                type="button"
                onClick={() => setMood(option)}
                className={
                  "rounded-full border px-3 py-1 text-xs transition-colors " +
                  (mood === option
                    ? "border-primary bg-primary/10 text-primary"
                    : "border-border text-muted-foreground")
                }
              >
                {option}
              </button>
            ))}
          </div>
          <div className="flex justify-end">
            <Button size="sm" onClick={addEntry}>
              <PenLine className="h-4 w-4" /> Save entry
            </Button>
          </div>
        </CardContent>
      </Card>

      <div className="relative">
        <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
        <Input
          className="pl-9"
          placeholder="Search your journal…"
          value={query}
          onChange={(event) => setQuery(event.target.value)}
        />
      </div>

      {filtered.length === 0 ? (
        <p className="text-sm text-muted-foreground">
          {entries.length === 0 ? "No entries yet. Your first one can be a single sentence." : "No matches."}
        </p>
      ) : (
        filtered.map((entry) => (
          <Card key={entry.id}>
            <CardContent className="space-y-2 p-4">
              <div className="flex items-center justify-between">
                <span className="rounded-full bg-secondary px-2 py-0.5 text-xs text-secondary-foreground">
                  {entry.mood}
                </span>
                <span className="text-xs text-muted-foreground">{formatDate(entry.createdAt)}</span>
              </div>
              <p className="whitespace-pre-wrap text-sm">{entry.body}</p>
              <div className="flex justify-end">
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label="Delete entry"
                  onClick={() => onChange(entries.filter((item) => item.id !== entry.id))}
                >
                  <Trash2 className="h-4 w-4" />
                </Button>
              </div>
            </CardContent>
          </Card>
        ))
      )}
    </div>
  );
}

/* ----------------------------- Prompts ----------------------------- */

function PromptsView({
  answers,
  onChange,
}: {
  answers: { id: string; date: string; prompt: string; text: string; updatedAt: string }[];
  onChange: (answers: { id: string; date: string; prompt: string; text: string; updatedAt: string }[]) => void;
}) {
  const today = todayKey();
  const todayPrompt = useMemo(() => promptFor(), []);
  const existing = answers.find((answer) => answer.date === today) ?? null;
  const [draft, setDraft] = useState(existing?.text ?? "");
  const [editing, setEditing] = useState(false);

  const history = useMemo(
    () => [...answers].filter((answer) => answer.date !== today).sort((a, b) => b.date.localeCompare(a.date)),
    [answers, today],
  );

  function save() {
    const text = draft.trim();
    if (!text) return;
    const filtered = answers.filter((answer) => answer.date !== today);
    onChange([
      ...filtered,
      {
        id: existing?.id ?? uid(),
        date: today,
        prompt: todayPrompt,
        text,
        updatedAt: new Date().toISOString(),
      },
    ]);
    setEditing(false);
  }

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-xl font-semibold">Daily love prompts</h1>
        <p className="text-sm text-muted-foreground">A new gentle question, every day.</p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">{todayPrompt}</CardTitle>
        </CardHeader>
        <CardContent className="space-y-3">
          {existing && !editing ? (
            <>
              <p className="whitespace-pre-wrap rounded-lg bg-secondary/60 p-3 text-sm">{existing.text}</p>
              <Button size="sm" variant="outline" onClick={() => { setDraft(existing.text); setEditing(true); }}>
                Edit today&apos;s answer
              </Button>
            </>
          ) : (
            <>
              <Textarea
                rows={4}
                placeholder="Take your time…"
                value={draft}
                onChange={(event) => setDraft(event.target.value)}
              />
              <div className="flex justify-end gap-2">
                {editing && (
                  <Button size="sm" variant="ghost" onClick={() => setEditing(false)}>
                    Cancel
                  </Button>
                )}
                <Button size="sm" onClick={save}>
                  Save
                </Button>
              </div>
            </>
          )}
        </CardContent>
      </Card>

      <div>
        <h2 className="mb-2 text-sm font-medium text-muted-foreground">Previous reflections</h2>
        {history.length === 0 ? (
          <p className="text-sm text-muted-foreground">Nothing saved yet — come back tomorrow.</p>
        ) : (
          <div className="space-y-3">
            {history.map((answer) => (
              <Card key={answer.id}>
                <CardContent className="space-y-2 p-4">
                  <div className="flex items-center justify-between">
                    <span className="text-xs text-muted-foreground">{answer.date}</span>
                    <Button
                      variant="ghost"
                      size="icon-sm"
                      aria-label="Delete answer"
                      onClick={() => onChange(answers.filter((item) => item.id !== answer.id))}
                    >
                      <Trash2 className="h-4 w-4" />
                    </Button>
                  </div>
                  <p className="text-sm font-medium">{answer.prompt}</p>
                  <p className="whitespace-pre-wrap text-sm text-muted-foreground">{answer.text}</p>
                </CardContent>
              </Card>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}

/* ----------------------------- Recovery ----------------------------- */

function RecoveryView({
  recovery,
  onChange,
}: {
  recovery: Record<string, string[]>;
  onChange: (recovery: Record<string, string[]>) => void;
}) {
  const total = allActivityIds().length;
  const done = Object.keys(recovery).length;
  const progress = Math.round((done / Math.max(1, total)) * 100);

  function toggle(activityId: string) {
    const next = { ...recovery };
    if (next[activityId]) {
      delete next[activityId];
    } else {
      next[activityId] = [new Date().toISOString()];
    }
    onChange(next);
  }

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-xl font-semibold">Love recovery</h1>
        <p className="text-sm text-muted-foreground">
          Small, self-directed rituals. Progress is saved to your account on this device.
        </p>
      </div>

      <Card>
        <CardContent className="space-y-2 p-4">
          <div className="flex items-center justify-between text-sm">
            <span>{done} of {total} rituals</span>
            <span className="text-muted-foreground">{progress}%</span>
          </div>
          <Progress value={progress} />
        </CardContent>
      </Card>

      {RECOVERY_CATEGORIES.map((category) => (
        <Card key={category.id}>
          <CardHeader>
            <CardTitle className="flex items-center gap-2 text-base">
              <span>{category.emoji}</span> {category.title}
            </CardTitle>
            <p className="text-sm text-muted-foreground">{category.blurb}</p>
          </CardHeader>
          <CardContent className="space-y-2">
            {category.activities.map((activity) => {
              const complete = Boolean(recovery[activity.id]);
              return (
                <button
                  key={activity.id}
                  type="button"
                  onClick={() => toggle(activity.id)}
                  className={
                    "flex w-full items-center gap-3 rounded-lg border p-3 text-left text-sm transition-colors " +
                    (complete
                      ? "border-primary/50 bg-primary/5 text-foreground"
                      : "border-border hover:border-primary/40")
                  }
                >
                  <span
                    className={
                      "flex h-5 w-5 items-center justify-center rounded-full border text-xs " +
                      (complete ? "border-primary bg-primary text-primary-foreground" : "border-muted-foreground/40")
                    }
                  >
                    {complete ? "✓" : ""}
                  </span>
                  <span className={complete ? "line-through decoration-primary/40" : ""}>{activity.label}</span>
                </button>
              );
            })}
          </CardContent>
        </Card>
      ))}

      <p className="rounded-lg bg-muted/60 p-3 text-xs text-muted-foreground">
        Love Continuation offers self-reflection tools, not medical advice or therapy. If you are in
        crisis or struggling to cope, please reach out to a qualified professional or a local support line.
      </p>
    </div>
  );
}

/* ----------------------------- Journey ----------------------------- */

function JourneyView({ stats, model }: { stats: Stats; model: Store }) {
  const progress = Math.round((stats.activityCount / Math.max(1, stats.totalActivities)) * 100);

  const achievements = [
    { id: "first-journal", label: "First reflection", unlocked: stats.journalCount >= 1 },
    { id: "five-journal", label: "Five journal entries", unlocked: stats.journalCount >= 5 },
    { id: "first-prompt", label: "Answered a daily prompt", unlocked: stats.promptCount >= 1 },
    { id: "week-streak", label: "7-day streak", unlocked: stats.streak >= 7 },
    { id: "ten-rituals", label: "10 recovery rituals", unlocked: stats.activityCount >= 10 },
    { id: "checkin", label: "Checked in with yourself", unlocked: stats.checkinCount >= 1 },
  ];

  const recent = useMemo(() => {
    const items: { at: string; label: string }[] = [
      ...model.journal.map((entry) => ({ at: entry.createdAt, label: `Journal · ${entry.mood}` })),
      ...model.prompts.map((answer) => ({ at: answer.updatedAt, label: "Daily prompt answered" })),
      ...model.checkins.map((checkin) => ({ at: checkin.createdAt, label: `Check-in · ${checkin.mood}` })),
    ];
    return items.sort((a, b) => b.at.localeCompare(a.at)).slice(0, 8);
  }, [model]);

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-xl font-semibold">Your love journey</h1>
        <p className="text-sm text-muted-foreground">Built from what you have actually saved here.</p>
      </div>

      <div className="grid grid-cols-2 gap-3">
        <StatCard label="Love points" value={stats.points} />
        <StatCard label="Journal entries" value={stats.journalCount} />
        <StatCard label="Prompts answered" value={stats.promptCount} />
        <StatCard label="Rituals completed" value={stats.activityCount} />
        <StatCard label="Day streak" value={stats.streak} />
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Recovery progress</CardTitle>
        </CardHeader>
        <CardContent className="space-y-2">
          <Progress value={progress} />
          <p className="text-xs text-muted-foreground">
            {stats.activityCount} of {stats.totalActivities} rituals ({progress}%).
          </p>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Milestones</CardTitle>
        </CardHeader>
        <CardContent className="grid grid-cols-2 gap-2">
          {achievements.map((achievement) => (
            <div
              key={achievement.id}
              className={
                "flex items-center gap-2 rounded-lg border p-3 text-sm " +
                (achievement.unlocked ? "border-primary/50 bg-primary/5" : "border-dashed opacity-60")
              }
            >
              <span>{achievement.unlocked ? "🏅" : "🔒"}</span>
              <span>{achievement.label}</span>
            </div>
          ))}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Recent activity</CardTitle>
        </CardHeader>
        <CardContent className="space-y-2">
          {recent.length === 0 ? (
            <p className="text-sm text-muted-foreground">Nothing yet. Your first entry starts the story.</p>
          ) : (
            recent.map((item, index) => (
              <div key={index} className="flex items-center justify-between text-sm">
                <span>{item.label}</span>
                <span className="text-xs text-muted-foreground">{formatDate(item.at)}</span>
              </div>
            ))
          )}
        </CardContent>
      </Card>
    </div>
  );
}

function StatCard({ label, value }: { label: string; value: number }) {
  return (
    <Card>
      <CardContent className="p-4">
        <p className="text-2xl font-semibold text-primary">{value}</p>
        <p className="text-xs text-muted-foreground">{label}</p>
      </CardContent>
    </Card>
  );
}

/* ----------------------------- Profile ----------------------------- */

function ProfileView({
  email,
  profile,
  stats,
  onSaved,
  onOpenSettings,
  onDeleted,
}: {
  email: string | null;
  profile: { id: string; username: string; display_name: string; bio: string; avatar_url: string | null } | null;
  stats: Stats;
  onSaved: () => void;
  onOpenSettings: () => void;
  onDeleted: () => void;
}) {
  const [displayName, setDisplayName] = useState(profile?.display_name ?? "");
  const [bio, setBio] = useState(profile?.bio ?? "");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    setDisplayName(profile?.display_name ?? "");
    setBio(profile?.bio ?? "");
  }, [profile]);

  async function saveProfile() {
    setBusy(true);
    setMessage(null);
    try {
      const { error } = await db
        .from("profiles")
        .update({ display_name: displayName, bio })
        .eq("id", profile?.id);
      if (error) throw error;
      setMessage("Profile updated.");
      onSaved();
    } catch {
      setMessage("Could not save your profile right now.");
    } finally {
      setBusy(false);
    }
  }

  async function signOut() {
    await supabase.auth.signOut();
  }

  async function deleteAccount() {
    const confirmed = window.confirm(
      "Delete your account? This removes your profile, posts, and saves. This cannot be undone.",
    );
    if (!confirmed) return;
    setBusy(true);
    try {
      await db.rpc("delete_my_account");
    } catch {
      /* fall through to local cleanup + sign out */
    }
    onDeleted();
    await supabase.auth.signOut();
  }

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-xl font-semibold">Your profile</h1>
        <p className="text-sm text-muted-foreground">{email}</p>
      </div>

      <Card>
        <CardContent className="space-y-3 p-4">
          <label className="text-sm font-medium" htmlFor="displayName">Display name</label>
          <Input id="displayName" value={displayName} onChange={(event) => setDisplayName(event.target.value)} />
          <label className="text-sm font-medium" htmlFor="bio">Bio</label>
          <Textarea id="bio" rows={3} value={bio} onChange={(event) => setBio(event.target.value)} />
          {message && <p className="text-sm text-muted-foreground">{message}</p>}
          <div className="flex justify-end">
            <Button size="sm" onClick={saveProfile} disabled={busy}>
              Save
            </Button>
          </div>
        </CardContent>
      </Card>

      <div className="grid grid-cols-2 gap-3">
        <StatCard label="Love points" value={stats.points} />
        <StatCard label="Journal entries" value={stats.journalCount} />
        <StatCard label="Day streak" value={stats.streak} />
      </div>

      <Card>
        <CardContent className="flex flex-col gap-2 p-4">
          <Button variant="outline" onClick={onOpenSettings}>
            <Settings className="h-4 w-4" /> Celebration &amp; settings
          </Button>
          <Button variant="outline" onClick={signOut}>
            <LogOut className="h-4 w-4" /> Sign out
          </Button>
          <Button variant="destructive" onClick={deleteAccount} disabled={busy}>
            <Trash2 className="h-4 w-4" /> Delete account
          </Button>
        </CardContent>
      </Card>

      <p className="text-center text-xs text-muted-foreground">
        {ENCOURAGEMENTS[0]}
      </p>
    </div>
  );
}

/* ----------------------------- Settings ----------------------------- */

function SettingsView({
  celebration,
  onChange,
  onPreview,
  onBack,
}: {
  celebration: string;
  onChange: (id: string) => void;
  onPreview: () => void;
  onBack: () => void;
}) {
  const selected = celebrationById(celebration);

  return (
    <div className="space-y-4">
      <div className="flex items-center gap-3">
        <Button variant="ghost" size="icon-sm" aria-label="Back to profile" onClick={onBack}>
          <ChevronLeft className="h-4 w-4" />
        </Button>
        <div>
          <h1 className="text-xl font-semibold">Celebration settings</h1>
          <p className="text-sm text-muted-foreground">Pick the GIF or animation that plays when you post.</p>
        </div>
      </div>

      <Card>
        <CardContent className="flex items-center gap-4 p-4">
          <span className="flex h-16 w-16 shrink-0 items-center justify-center overflow-hidden rounded-2xl bg-gradient-to-br from-rose-100 to-violet-100">
            {selected.kind === "gif" && selected.url ? (
              <img src={selected.url} alt="" className="h-full w-full object-cover" />
            ) : (
              <Heart className="h-7 w-7 fill-rose-400 text-rose-400" />
            )}
          </span>
          <div className="min-w-0 flex-1">
            <p className="text-sm font-medium">{selected.label}</p>
            <p className="text-xs text-muted-foreground">
              This shows full-screen the moment your post is shared.
            </p>
          </div>
          <Button variant="outline" size="sm" onClick={onPreview}>
            <Play className="h-4 w-4" /> Preview
          </Button>
        </CardContent>
      </Card>

      <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
        {CELEBRATION_OPTIONS.map((option) => {
          const active = option.id === celebration;
          return (
            <button
              key={option.id}
              type="button"
              onClick={() => onChange(option.id)}
              className={
                "overflow-hidden rounded-xl border text-left transition-all " +
                (active
                  ? "border-primary ring-2 ring-primary/40"
                  : "border-border hover:border-primary/40")
              }
            >
              <div className="flex h-24 items-center justify-center overflow-hidden bg-gradient-to-br from-rose-50 to-violet-50">
                {option.kind === "gif" && option.url ? (
                  <img src={option.url} alt={option.label} className="h-full w-full object-cover" />
                ) : (
                  <Heart className="h-6 w-6 fill-rose-400 text-rose-400" />
                )}
              </div>
              <div className="flex items-center justify-between gap-1 p-2">
                <span className="truncate text-xs font-medium">{option.label}</span>
                {active && <span className="shrink-0 text-[10px] font-semibold text-primary">On</span>}
              </div>
            </button>
          );
        })}
      </div>

      <p className="rounded-lg bg-muted/60 p-3 text-xs text-muted-foreground">
        You earn {LOVE_POINTS_PER_POST} love points every time you share a post, and your chosen
        celebration plays on screen.
      </p>
    </div>
  );
}

/* ----------------------------- Celebration overlay ----------------------------- */

function CelebrationOverlay({ option }: { option: CelebrationOption }) {
  const style = option.kind === "gif" ? "hearts" : option.id;

  const particles = useMemo(() => {
    const count = style === "confetti" ? 44 : style === "sparkles" ? 30 : style === "love-rain" ? 30 : 24;
    return Array.from({ length: count }, (_, index) => ({
      id: index,
      left: Math.random() * 100,
      top: Math.random() * 90,
      delay: Math.random() * 1.4,
      duration: 2.4 + Math.random() * 1.8,
      size: 12 + Math.random() * 22,
      rotate: Math.random() * 360,
    }));
  }, [style]);

  const confettiColors = ["#f472b6", "#c084fc", "#fbbf24", "#60a5fa", "#34d399"];

  return (
    <div className="lc-overlay" aria-hidden="true">
      {particles.map((particle) => {
        if (style === "confetti") {
          return (
            <span
              key={particle.id}
              className="lc-particle"
              style={{
                left: `${particle.left}%`,
                width: `${particle.size * 0.4}px`,
                height: `${particle.size}px`,
                borderRadius: "2px",
                background: confettiColors[particle.id % confettiColors.length],
                transform: `rotate(${particle.rotate}deg)`,
                animation: `lc-confetti-fall ${particle.duration}s linear ${particle.delay}s infinite`,
              }}
            />
          );
        }
        if (style === "sparkles") {
          return (
            <span
              key={particle.id}
              className="lc-particle"
              style={{
                left: `${particle.left}%`,
                top: `${particle.top}%`,
                bottom: "auto",
                animation: `lc-sparkle ${particle.duration}s ease-in-out ${particle.delay}s infinite`,
              }}
            >
              <Sparkles className="text-amber-300" style={{ width: particle.size, height: particle.size }} />
            </span>
          );
        }
        return (
          <span
            key={particle.id}
            className="lc-particle"
            style={{
              left: `${particle.left}%`,
              animation: `lc-heart-float ${particle.duration}s ease-in ${particle.delay}s infinite`,
            }}
          >
            <Heart
              className="fill-rose-400 text-rose-400"
              style={{ width: particle.size, height: particle.size }}
            />
          </span>
        );
      })}

      {option.kind === "gif" && option.url && (
        <div className="absolute inset-0 flex items-center justify-center">
          <img
            src={option.url}
            alt={option.label}
            className="lc-pop max-h-[40vh] max-w-[80vw] rounded-2xl shadow-2xl"
          />
        </div>
      )}

      <div className="absolute inset-x-0 top-24 flex justify-center">
        <div className="lc-badge flex items-center gap-2 rounded-full bg-white/95 px-5 py-2.5 text-sm font-semibold text-rose-500 shadow-xl ring-1 ring-rose-200">
          <Gift className="h-4 w-4" /> +{LOVE_POINTS_PER_POST} love points
        </div>
      </div>
    </div>
  );
}

-- LOVE CONTINUATION — Feature migration (journal, prompts, recovery, journey)
-- Run this in your Supabase project SQL editor AFTER 001.
-- All tables are PRIVATE to their owner via Row Level Security.

-- ---------------------------------------------------------------------------
-- Private Love Journal
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.journal_entries (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  title text NOT NULL DEFAULT '',
  content text NOT NULL,
  mood text,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS journal_user_idx ON public.journal_entries (user_id, created_at DESC);
GRANT SELECT, INSERT, UPDATE, DELETE ON public.journal_entries TO authenticated;
ALTER TABLE public.journal_entries ENABLE ROW LEVEL SECURITY;
-- Owner-only: journal entries are private and never appear in any public feed.
CREATE POLICY "journal_select_own" ON public.journal_entries FOR SELECT TO authenticated USING (auth.uid() = user_id);
CREATE POLICY "journal_insert_own" ON public.journal_entries FOR INSERT TO authenticated WITH CHECK (auth.uid() = user_id);
CREATE POLICY "journal_update_own" ON public.journal_entries FOR UPDATE TO authenticated USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "journal_delete_own" ON public.journal_entries FOR DELETE TO authenticated USING (auth.uid() = user_id);

-- ---------------------------------------------------------------------------
-- Daily Love Prompts (one answer per prompt per day, private)
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.daily_prompt_answers (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  prompt_key text NOT NULL,
  prompt_text text NOT NULL,
  answer text NOT NULL,
  prompt_date date NOT NULL DEFAULT (now() AT TIME ZONE 'utc')::date,
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (user_id, prompt_date)
);
CREATE INDEX IF NOT EXISTS prompt_user_idx ON public.daily_prompt_answers (user_id, prompt_date DESC);
GRANT SELECT, INSERT, UPDATE, DELETE ON public.daily_prompt_answers TO authenticated;
ALTER TABLE public.daily_prompt_answers ENABLE ROW LEVEL SECURITY;
CREATE POLICY "prompt_select_own" ON public.daily_prompt_answers FOR SELECT TO authenticated USING (auth.uid() = user_id);
CREATE POLICY "prompt_insert_own" ON public.daily_prompt_answers FOR INSERT TO authenticated WITH CHECK (auth.uid() = user_id);
CREATE POLICY "prompt_update_own" ON public.daily_prompt_answers FOR UPDATE TO authenticated USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "prompt_delete_own" ON public.daily_prompt_answers FOR DELETE TO authenticated USING (auth.uid() = user_id);

-- ---------------------------------------------------------------------------
-- Love Recovery activity completions (private progress)
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.recovery_completions (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  activity_key text NOT NULL,
  activity_title text NOT NULL,
  category text NOT NULL,
  completed_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (user_id, activity_key)
);
CREATE INDEX IF NOT EXISTS recovery_user_idx ON public.recovery_completions (user_id, completed_at DESC);
GRANT SELECT, INSERT, UPDATE, DELETE ON public.recovery_completions TO authenticated;
ALTER TABLE public.recovery_completions ENABLE ROW LEVEL SECURITY;
CREATE POLICY "recovery_select_own" ON public.recovery_completions FOR SELECT TO authenticated USING (auth.uid() = user_id);
CREATE POLICY "recovery_insert_own" ON public.recovery_completions FOR INSERT TO authenticated WITH CHECK (auth.uid() = user_id);
CREATE POLICY "recovery_delete_own" ON public.recovery_completions FOR DELETE TO authenticated USING (auth.uid() = user_id);

-- ---------------------------------------------------------------------------
-- Emotional check-ins (private)
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.emotional_checkins (
  id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id uuid NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
  mood text NOT NULL,
  note text NOT NULL DEFAULT '',
  created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS checkins_user_idx ON public.emotional_checkins (user_id, created_at DESC);
GRANT SELECT, INSERT, UPDATE, DELETE ON public.emotional_checkins TO authenticated;
ALTER TABLE public.emotional_checkins ENABLE ROW LEVEL SECURITY;
CREATE POLICY "checkins_select_own" ON public.emotional_checkins FOR SELECT TO authenticated USING (auth.uid() = user_id);
CREATE POLICY "checkins_insert_own" ON public.emotional_checkins FOR INSERT TO authenticated WITH CHECK (auth.uid() = user_id);
CREATE POLICY "checkins_delete_own" ON public.emotional_checkins FOR DELETE TO authenticated USING (auth.uid() = user_id);

-- ---------------------------------------------------------------------------
-- Secure account deletion
-- SECURITY DEFINER so an authenticated user can delete ONLY their own account.
-- Deleting from auth.users cascades to all owned rows via ON DELETE CASCADE.
-- ---------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.delete_my_account()
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
BEGIN
  IF auth.uid() IS NULL THEN
    RAISE EXCEPTION 'Not authenticated';
  END IF;
  DELETE FROM auth.users WHERE id = auth.uid();
END;
$$;

REVOKE ALL ON FUNCTION public.delete_my_account() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.delete_my_account() TO authenticated;

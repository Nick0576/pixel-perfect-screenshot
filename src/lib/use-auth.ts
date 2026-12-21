import { useEffect, useState } from "react";

import { supabase } from "@/integrations/supabase/client";

export type Profile = {
  id: string;
  username: string;
  display_name: string;
  bio: string;
  avatar_url: string | null;
};

export type AuthState = {
  loading: boolean;
  userId: string | null;
  email: string | null;
  profile: Profile | null;
};

const INITIAL: AuthState = { loading: true, userId: null, email: null, profile: null };

// eslint-disable-next-line @typescript-eslint/no-explicit-any
const db = supabase as any;

export function useAuth(): AuthState & { refreshProfile: () => void } {
  const [state, setState] = useState<AuthState>(INITIAL);
  const [tick, setTick] = useState(0);

  useEffect(() => {
    let active = true;

    async function resolve(userId: string | null, email: string | null) {
      if (!userId) {
        if (active) setState({ loading: false, userId: null, email: null, profile: null });
        return;
      }
      let profile: Profile | null = null;
      try {
        const { data } = await db
          .from("profiles")
          .select("id, username, display_name, bio, avatar_url")
          .eq("id", userId)
          .maybeSingle();
        profile = (data as Profile | null) ?? null;
      } catch {
        profile = null;
      }
      if (active) setState({ loading: false, userId, email, profile });
    }

    try {
      supabase.auth
        .getSession()
        .then(({ data }) => resolve(data.session?.user?.id ?? null, data.session?.user?.email ?? null))
        .catch(() => resolve(null, null));

      const { data: sub } = supabase.auth.onAuthStateChange((_event, session) => {
        void resolve(session?.user?.id ?? null, session?.user?.email ?? null);
      });

      return () => {
        active = false;
        sub.subscription.unsubscribe();
      };
    } catch {
      resolve(null, null);
      return () => {
        active = false;
      };
    }
  }, [tick]);

  return { ...state, refreshProfile: () => setTick((value) => value + 1) };
}

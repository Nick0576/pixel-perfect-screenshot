import { createFileRoute } from "@tanstack/react-router";

import LoveApp from "@/components/love-app";

export const Route = createFileRoute("/")({
  head: () => ({
    meta: [
      { title: "LOVE CONTINUATION" },
      {
        name: "description",
        content:
          "A gentle space to heal, reflect, and continue — a private journal, daily love prompts, self-guided love recovery, a love journey dashboard, and a supportive community.",
      },
    ],
  }),
  component: LoveApp,
});

import { motion } from "framer-motion";
import {
  GitBranch,
  Globe2,
  LineChart,
  RotateCcw,
  ScrollText,
  Shield,
  type LucideIcon,
} from "lucide-react";
import { cn } from "@/lib/utils";

interface Feature {
  Icon: LucideIcon;
  title: string;
  description: string;
}

const FEATURES: Feature[] = [
  {
    Icon: GitBranch,
    title: "Smart deployments",
    description:
      "Trigger releases with explicit lifecycle stages. PENDING → IN_PROGRESS → SUCCESS or FAILED with full duration tracking.",
  },
  {
    Icon: RotateCcw,
    title: "Rollback support",
    description:
      "One click reverses a SUCCESS or FAILED release and stamps a sibling rollback record so the timeline stays clean.",
  },
  {
    Icon: ScrollText,
    title: "Audit trail",
    description:
      "Every action — register, deploy, status change, rollback — lands in an append-only log scoped to your tenant.",
  },
  {
    Icon: Shield,
    title: "JWT security",
    description:
      "Stateless authentication with refresh-token rotation, BCrypt password storage, and role-aware route guards.",
  },
  {
    Icon: Globe2,
    title: "Environment management",
    description:
      "Group targets by DEV / STAGING / PROD, track per-environment health, and surface degradations early.",
  },
  {
    Icon: LineChart,
    title: "Deployment insights",
    description:
      "Live success rate, average duration, status distribution, and recent failures rendered straight from your data.",
  },
];

export function LandingFeatures() {
  return (
    <section
      id="features"
      className="container relative py-20 md:py-28 theme-transition"
    >
      <div className="mx-auto max-w-2xl text-center">
        <h2 className="text-3xl font-semibold tracking-tight md:text-4xl">
          Everything a release pipeline needs
        </h2>
        <p className="mt-3 text-muted-foreground">
          Six focused capabilities, no plugin marketplace, no surprise add-ons.
        </p>
      </div>

      <div className="mt-12 grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {FEATURES.map((feat, i) => (
          <motion.div
            key={feat.title}
            initial={{ opacity: 0, y: 16 }}
            whileInView={{ opacity: 1, y: 0 }}
            viewport={{ once: true, margin: "-80px" }}
            transition={{ duration: 0.35, delay: i * 0.05, ease: "easeOut" }}
          >
            <FeatureCard {...feat} />
          </motion.div>
        ))}
      </div>
    </section>
  );
}

function FeatureCard({ Icon, title, description }: Feature) {
  return (
    <div
      className={cn(
        "group relative h-full rounded-xl border border-border bg-card p-6",
        "transition-all duration-200 hover:-translate-y-0.5 hover:border-primary/40 hover:shadow-lg"
      )}
    >
      <div className="absolute inset-x-0 -top-px h-px bg-gradient-to-r from-transparent via-primary/40 to-transparent opacity-0 transition-opacity group-hover:opacity-100" />
      <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-primary/10 text-primary">
        <Icon className="h-5 w-5" />
      </div>
      <h3 className="mt-4 text-base font-semibold">{title}</h3>
      <p className="mt-1.5 text-sm leading-relaxed text-muted-foreground">
        {description}
      </p>
    </div>
  );
}

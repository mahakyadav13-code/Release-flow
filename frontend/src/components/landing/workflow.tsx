import { motion } from "framer-motion";
import { CheckCircle2, GitCommit, PlayCircle, RotateCcw } from "lucide-react";

const STEPS = [
  {
    Icon: GitCommit,
    title: "Trigger",
    body: "Submit a deployment with service name, version, commit SHA and notes.",
  },
  {
    Icon: PlayCircle,
    title: "Roll out",
    body: "Promote PENDING to IN_PROGRESS. Duration is captured automatically.",
  },
  {
    Icon: CheckCircle2,
    title: "Confirm",
    body: "Mark SUCCESS or FAILED. Status, duration, and audit entry are recorded.",
  },
  {
    Icon: RotateCcw,
    title: "Rollback",
    body: "One click on a finished release stamps a sibling rollback record.",
  },
];

export function LandingWorkflow() {
  return (
    <section
      id="workflow"
      className="container py-20 md:py-28 theme-transition"
    >
      <div className="mx-auto max-w-2xl text-center">
        <h2 className="text-3xl font-semibold tracking-tight md:text-4xl">
          Lifecycle you can reason about
        </h2>
        <p className="mt-3 text-muted-foreground">
          Four explicit stages, no hidden state machine surprises.
        </p>
      </div>

      <div className="mt-12 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {STEPS.map((step, i) => (
          <motion.div
            key={step.title}
            initial={{ opacity: 0, y: 16 }}
            whileInView={{ opacity: 1, y: 0 }}
            viewport={{ once: true, margin: "-80px" }}
            transition={{ duration: 0.35, delay: i * 0.06, ease: "easeOut" }}
            className="relative rounded-xl border border-border bg-card p-5"
          >
            <div className="flex items-center gap-3">
              <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-primary/10 text-primary">
                <step.Icon className="h-4.5 w-4.5" />
              </div>
              <span className="text-xs font-medium uppercase tracking-wider text-muted-foreground">
                Step {i + 1}
              </span>
            </div>
            <h3 className="mt-4 text-base font-semibold">{step.title}</h3>
            <p className="mt-1.5 text-sm leading-relaxed text-muted-foreground">
              {step.body}
            </p>
          </motion.div>
        ))}
      </div>
    </section>
  );
}

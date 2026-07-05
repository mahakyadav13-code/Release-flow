import { useEffect, useState } from "react";
import { motion } from "framer-motion";
import { Activity, Layers, Lock, ShieldCheck } from "lucide-react";
import { Skeleton } from "@/components/ui/skeleton";
import { Badge } from "@/components/ui/badge";
import {
  DeploymentStatusBadge,
  EnvironmentHealthBadge,
  EnvironmentTypeBadge,
} from "@/components/status-badges";
import { api, extractErrorMessage } from "@/lib/api";
import { useAuth } from "@/lib/auth-context";
import { formatPercent } from "@/lib/utils";
import type {
  DeploymentResponseDTO,
  DeploymentStatsResponseDTO,
  EnvironmentDTO,
  Page,
} from "@/lib/types";

/**
 * Live dashboard preview. When the visitor is authenticated, fetches real data
 * from the backend. Otherwise it displays empty-state placeholders explaining
 * what each panel will show after sign-in - no fake numbers.
 */
export function LandingPreview() {
  const { isAuthenticated } = useAuth();
  const [stats, setStats] = useState<DeploymentStatsResponseDTO | null>(null);
  const [envs, setEnvs] = useState<EnvironmentDTO[] | null>(null);
  const [recent, setRecent] = useState<DeploymentResponseDTO[] | null>(null);
  const [loading, setLoading] = useState(isAuthenticated);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!isAuthenticated) {
      setLoading(false);
      return;
    }
    let cancelled = false;
    (async () => {
      try {
        const [statsRes, envRes, depRes] = await Promise.all([
          api.get<DeploymentStatsResponseDTO>("/deployments/stats"),
          api.get<Page<EnvironmentDTO>>("/environments", {
            params: { size: 4 },
          }),
          api.get<Page<DeploymentResponseDTO>>("/deployments", {
            params: { size: 3, sort: "createdAt,desc" },
          }),
        ]);
        if (cancelled) return;
        setStats(statsRes.data);
        setEnvs(envRes.data.content);
        setRecent(depRes.data.content);
      } catch (err) {
        if (!cancelled) setError(extractErrorMessage(err));
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [isAuthenticated]);

  return (
    <section id="preview" className="container py-20 md:py-28">
      <div className="mx-auto max-w-2xl text-center">
        <h2 className="text-3xl font-semibold tracking-tight md:text-4xl">
          See your pipeline at a glance
        </h2>
        <p className="mt-3 text-muted-foreground">
          {isAuthenticated
            ? "Live snapshot from your organization."
            : "Sign in to see live data here. Until then this preview shows the layout."}
        </p>
      </div>

      <motion.div
        initial={{ opacity: 0, y: 24 }}
        whileInView={{ opacity: 1, y: 0 }}
        viewport={{ once: true, margin: "-80px" }}
        transition={{ duration: 0.4, ease: "easeOut" }}
        className="relative mt-12"
      >
        <div className="pointer-events-none absolute inset-x-0 -top-12 mx-auto h-32 w-2/3 rounded-full bg-primary/10 blur-3xl" />

        <div className="glass relative overflow-hidden rounded-2xl shadow-2xl">
          {/* Window chrome */}
          <div className="flex items-center justify-between border-b border-border/60 bg-card/40 px-4 py-2 backdrop-blur">
            <div className="flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rounded-full bg-destructive/70" />
              <span className="h-2.5 w-2.5 rounded-full bg-warning/70" />
              <span className="h-2.5 w-2.5 rounded-full bg-success/70" />
            </div>
            <div className="flex items-center gap-2 rounded-md border border-border bg-background/60 px-2 py-0.5 text-[11px] text-muted-foreground">
              <Lock className="h-3 w-3" />
              releaseflow.app/dashboard
            </div>
            <span className="w-12" />
          </div>

          <div className="grid gap-4 p-5 md:grid-cols-3">
            {/* Stat cards row */}
            <PreviewStat
              label="Total deployments"
              value={
                loading
                  ? null
                  : stats
                  ? String(stats.total)
                  : null
              }
              hint={isAuthenticated ? undefined : "Tracked once you trigger a release"}
            />
            <PreviewStat
              label="Success rate"
              value={
                loading
                  ? null
                  : stats
                  ? formatPercent(stats.successRate)
                  : null
              }
              hint={
                isAuthenticated
                  ? undefined
                  : "Calculated from your deployment history"
              }
            />
            <PreviewStat
              label="Active environments"
              value={loading ? null : envs ? String(envs.length) : null}
              hint={isAuthenticated ? undefined : "Add DEV, STAGING and PROD targets"}
            />

            {/* Recent deployments column */}
            <div className="rounded-lg border border-border/70 bg-card/40 p-4 md:col-span-2">
              <div className="mb-3 flex items-center justify-between">
                <h4 className="text-sm font-semibold">Recent deployments</h4>
                <Activity className="h-4 w-4 text-muted-foreground" />
              </div>
              {loading ? (
                <SkeletonList />
              ) : error ? (
                <EmptyState
                  message="Unable to load preview right now. Sign in to retry."
                />
              ) : recent && recent.length > 0 ? (
                <div className="space-y-2">
                  {recent.map((d) => (
                    <div
                      key={d.id}
                      className="flex items-center justify-between gap-3 rounded-md border border-border/60 bg-background/50 p-2.5"
                    >
                      <div className="min-w-0">
                        <p className="truncate text-sm font-medium">
                          {d.serviceName}{" "}
                          <span className="text-muted-foreground">
                            v{d.version}
                          </span>
                        </p>
                        <p className="truncate text-xs text-muted-foreground">
                          {d.environmentName ?? "—"}
                        </p>
                      </div>
                      <DeploymentStatusBadge status={d.status} />
                    </div>
                  ))}
                </div>
              ) : (
                <EmptyState message="Recent deployment activity will be shown here." />
              )}
            </div>

            {/* Environments column */}
            <div className="rounded-lg border border-border/70 bg-card/40 p-4">
              <div className="mb-3 flex items-center justify-between">
                <h4 className="text-sm font-semibold">Environments</h4>
                <Layers className="h-4 w-4 text-muted-foreground" />
              </div>
              {loading ? (
                <SkeletonList rows={3} />
              ) : envs && envs.length > 0 ? (
                <div className="space-y-2">
                  {envs.map((env) => (
                    <div
                      key={env.id}
                      className="rounded-md border border-border/60 bg-background/50 p-2.5"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <p className="truncate text-sm font-medium">
                          {env.name}
                        </p>
                        <EnvironmentTypeBadge type={env.type} />
                      </div>
                      <div className="mt-1.5">
                        <EnvironmentHealthBadge status={env.status} />
                      </div>
                    </div>
                  ))}
                </div>
              ) : (
                <EmptyState message="No environments configured yet." />
              )}
            </div>

            {/* Footer line */}
            <div className="md:col-span-3">
              <div className="flex items-center gap-2 rounded-md border border-border/60 bg-background/40 px-3 py-2 text-xs text-muted-foreground">
                <ShieldCheck className="h-3.5 w-3.5 text-success" />
                Tenant-isolated · JWT-protected ·
                <Badge variant="outline" className="ml-1">
                  RBAC
                </Badge>
              </div>
            </div>
          </div>
        </div>
      </motion.div>
    </section>
  );
}

function PreviewStat({
  label,
  value,
  hint,
}: {
  label: string;
  value: string | null;
  hint?: string;
}) {
  return (
    <div className="rounded-lg border border-border/70 bg-card/40 p-4">
      <p className="text-xs uppercase tracking-wider text-muted-foreground">
        {label}
      </p>
      {value === null ? (
        <Skeleton className="mt-2 h-7 w-20" />
      ) : (
        <p className="mt-1 text-2xl font-semibold tracking-tight">{value}</p>
      )}
      {hint && (
        <p className="mt-1 text-[11px] text-muted-foreground">{hint}</p>
      )}
    </div>
  );
}

function SkeletonList({ rows = 3 }: { rows?: number }) {
  return (
    <div className="space-y-2">
      {Array.from({ length: rows }).map((_, i) => (
        <Skeleton key={i} className="h-10 w-full" />
      ))}
    </div>
  );
}

function EmptyState({ message }: { message: string }) {
  return (
    <div className="rounded-md border border-dashed border-border/60 bg-background/30 p-4 text-center text-xs text-muted-foreground">
      {message}
    </div>
  );
}

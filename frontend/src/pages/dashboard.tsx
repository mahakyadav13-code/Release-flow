import { useCallback, useEffect, useState } from "react";
import {
  Activity,
  CheckCircle2,
  Clock,
  GaugeCircle,
  Layers,
  XCircle,
} from "lucide-react";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { StatCard } from "@/components/stat-card";
import { DeploymentStatusChart } from "@/components/deployment-pie";
import { Skeleton } from "@/components/ui/skeleton";
import { Button } from "@/components/ui/button";
import { RefreshCcw } from "lucide-react";
import {
  DeploymentStatusBadge,
  EnvironmentHealthBadge,
  EnvironmentTypeBadge,
} from "@/components/status-badges";
import { api, extractErrorMessage } from "@/lib/api";
import { formatDuration, formatPercent } from "@/lib/utils";
import type {
  DeploymentStatsResponseDTO,
  EnvironmentDTO,
  Page,
} from "@/lib/types";

export default function DashboardPage() {
  const [stats, setStats] = useState<DeploymentStatsResponseDTO | null>(null);
  const [envs, setEnvs] = useState<EnvironmentDTO[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [statsRes, envRes] = await Promise.all([
        api.get<DeploymentStatsResponseDTO>("/deployments/stats"),
        api.get<Page<EnvironmentDTO>>("/environments", {
          params: { size: 6, page: 0 },
        }),
      ]);
      setStats(statsRes.data);
      setEnvs(envRes.data.content);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-8 w-64" />
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {Array.from({ length: 4 }).map((_, i) => (
            <Skeleton key={i} className="h-24" />
          ))}
        </div>
        <Skeleton className="h-72" />
      </div>
    );
  }

  if (error) {
    return (
      <div className="flex items-center justify-between gap-3 rounded-md border border-destructive/30 bg-destructive/10 p-4 text-sm text-destructive">
        <span>{error}</span>
        <Button size="sm" variant="outline" onClick={load}>
          <RefreshCcw className="h-3.5 w-3.5" />
          Retry
        </Button>
      </div>
    );
  }

  if (!stats) return null;

  const success = stats.countsByStatus.SUCCESS ?? 0;
  const failed = stats.countsByStatus.FAILED ?? 0;
  const inProgress = stats.countsByStatus.IN_PROGRESS ?? 0;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Dashboard</h1>
        <p className="text-sm text-muted-foreground">
          Real-time view of your deployment pipelines and environments
        </p>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Total deployments"
          value={String(stats.total)}
          Icon={Activity}
          tone="info"
        />
        <StatCard
          label="Success rate"
          value={formatPercent(stats.successRate)}
          Icon={CheckCircle2}
          tone="success"
          hint={`${success} successful · ${failed} failed`}
        />
        <StatCard
          label="Avg duration"
          value={formatDuration(stats.averageDurationMs ?? null)}
          Icon={GaugeCircle}
          tone="default"
          hint="Across SUCCESS deployments"
        />
        <StatCard
          label="In progress"
          value={String(inProgress)}
          Icon={Clock}
          tone="warning"
        />
      </div>

      <div className="grid gap-4 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader>
            <CardTitle>Status breakdown</CardTitle>
            <CardDescription>
              Distribution across deployment lifecycle states
            </CardDescription>
          </CardHeader>
          <CardContent>
            <DeploymentStatusChart counts={stats.countsByStatus} />
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex-row items-center justify-between">
            <div>
              <CardTitle>Recent failures</CardTitle>
              <CardDescription>Latest failed deployments</CardDescription>
            </div>
            <XCircle className="h-5 w-5 text-destructive" />
          </CardHeader>
          <CardContent className="space-y-3">
            {stats.recentFailures.length === 0 ? (
              <p className="rounded-md bg-success/5 p-3 text-xs text-success">
                No failures — all systems nominal.
              </p>
            ) : (
              stats.recentFailures.map((f) => (
                <div
                  key={f.id}
                  className="flex items-center justify-between gap-3 rounded-md border border-border bg-secondary/40 p-2.5"
                >
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium">
                      {f.serviceName}
                    </p>
                    <p className="truncate text-xs text-muted-foreground">
                      v{f.version} · {f.environmentName ?? "unknown env"}
                    </p>
                  </div>
                  <DeploymentStatusBadge status={f.status} />
                </div>
              ))
            )}
          </CardContent>
        </Card>
      </div>

      <Card>
        <CardHeader className="flex-row items-center justify-between">
          <div>
            <CardTitle>Environment health</CardTitle>
            <CardDescription>
              First {envs.length} environment{envs.length === 1 ? "" : "s"} in
              your organization
            </CardDescription>
          </div>
          <Layers className="h-5 w-5 text-muted-foreground" />
        </CardHeader>
        <CardContent className="grid gap-3 md:grid-cols-2 lg:grid-cols-3">
          {envs.length === 0 && (
            <p className="text-sm text-muted-foreground">
              No environments yet. Create one from the Environments page.
            </p>
          )}
          {envs.map((env) => (
            <div
              key={env.id}
              className="flex items-start justify-between gap-3 rounded-md border border-border bg-secondary/40 p-3 transition-colors hover:border-primary/40"
            >
              <div className="min-w-0">
                <p className="truncate text-sm font-medium">{env.name}</p>
                <p className="truncate text-xs text-muted-foreground">
                  {env.endpointUrl ?? "no endpoint"}
                </p>
                <div className="mt-2 flex flex-wrap items-center gap-1.5">
                  <EnvironmentTypeBadge type={env.type} />
                  <EnvironmentHealthBadge status={env.status} />
                </div>
              </div>
            </div>
          ))}
        </CardContent>
      </Card>
    </div>
  );
}

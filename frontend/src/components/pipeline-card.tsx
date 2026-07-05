import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import {
  DeploymentStatusBadge,
} from "@/components/status-badges";
import type { DeploymentResponseDTO } from "@/lib/types";
import { formatDuration, cn } from "@/lib/utils";
import { formatDistanceToNow } from "date-fns";
import { GitBranch, Hash, Server } from "lucide-react";

interface PipelineCardProps {
  deployment: DeploymentResponseDTO;
  canMutate: boolean;
  onAdvance?: (id: string) => void;
  onRollback?: (id: string) => void;
}

export function PipelineCard({
  deployment: d,
  canMutate,
  onAdvance,
  onRollback,
}: PipelineCardProps) {
  const stages: { name: string; reached: boolean; active: boolean }[] = [
    { name: "Pending", reached: true, active: d.status === "PENDING" },
    {
      name: "In progress",
      reached:
        d.status === "IN_PROGRESS" ||
        d.status === "SUCCESS" ||
        d.status === "FAILED" ||
        d.status === "ROLLED_BACK",
      active: d.status === "IN_PROGRESS",
    },
    {
      name:
        d.status === "FAILED"
          ? "Failed"
          : d.status === "ROLLED_BACK"
          ? "Rolled back"
          : "Success",
      reached:
        d.status === "SUCCESS" ||
        d.status === "FAILED" ||
        d.status === "ROLLED_BACK",
      active:
        d.status === "SUCCESS" ||
        d.status === "FAILED" ||
        d.status === "ROLLED_BACK",
    },
  ];

  const showAdvance =
    canMutate && (d.status === "PENDING" || d.status === "IN_PROGRESS");
  const showRollback =
    canMutate && (d.status === "SUCCESS" || d.status === "FAILED");

  return (
    <Card className="p-5 transition-all hover:border-primary/40 animate-slide-up">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="min-w-0 space-y-1">
          <div className="flex items-center gap-2">
            <h3 className="truncate text-base font-semibold">
              {d.serviceName}
            </h3>
            <DeploymentStatusBadge status={d.status} />
          </div>
          <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-muted-foreground">
            <span className="inline-flex items-center gap-1">
              <GitBranch className="h-3 w-3" /> v{d.version}
            </span>
            {d.commitSha && (
              <span className="inline-flex items-center gap-1">
                <Hash className="h-3 w-3" /> {d.commitSha.slice(0, 8)}
              </span>
            )}
            <span className="inline-flex items-center gap-1">
              <Server className="h-3 w-3" /> {d.environmentName ?? "—"}
            </span>
            <span>
              {d.createdAt
                ? `triggered ${formatDistanceToNow(new Date(d.createdAt))} ago`
                : ""}
            </span>
          </div>
        </div>

        <div className="flex gap-2">
          {showAdvance && d.status === "PENDING" && (
            <Button
              size="sm"
              variant="outline"
              onClick={() => onAdvance?.(d.id)}
            >
              Start
            </Button>
          )}
          {showAdvance && d.status === "IN_PROGRESS" && (
            <>
              <Button size="sm" onClick={() => onAdvance?.(d.id)}>
                Mark success
              </Button>
            </>
          )}
          {showRollback && (
            <Button
              size="sm"
              variant="outline"
              onClick={() => onRollback?.(d.id)}
            >
              Rollback
            </Button>
          )}
        </div>
      </div>

      {/* Pipeline rail */}
      <div className="mt-5 flex items-center gap-2">
        {stages.map((stage, i) => (
          <div key={i} className="flex flex-1 items-center gap-2">
            <div
              className={cn(
                "h-2 flex-1 rounded-full transition-all",
                stage.reached
                  ? d.status === "FAILED" && i === 2
                    ? "bg-destructive"
                    : d.status === "ROLLED_BACK" && i === 2
                    ? "bg-muted-foreground/40"
                    : "bg-primary"
                  : "bg-border",
                stage.active && d.status === "IN_PROGRESS" && "animate-pulse"
              )}
            />
            <span
              className={cn(
                "shrink-0 text-[11px] uppercase tracking-wide",
                stage.reached ? "text-foreground" : "text-muted-foreground"
              )}
            >
              {stage.name}
            </span>
          </div>
        ))}
      </div>

      <div className="mt-4 grid grid-cols-2 gap-3 text-xs sm:grid-cols-4">
        <Stat label="Duration" value={formatDuration(d.durationMs)} />
        <Stat
          label="Started"
          value={d.startedAt ? new Date(d.startedAt).toLocaleString() : "—"}
        />
        <Stat
          label="Completed"
          value={
            d.completedAt ? new Date(d.completedAt).toLocaleString() : "—"
          }
        />
        <Stat
          label="Rollback of"
          value={d.rollbackOfId ? d.rollbackOfId.slice(0, 8) : "—"}
        />
      </div>
    </Card>
  );
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-md border border-border bg-secondary/40 p-2">
      <p className="text-[10px] uppercase tracking-wider text-muted-foreground">
        {label}
      </p>
      <p className="truncate text-sm font-medium">{value}</p>
    </div>
  );
}

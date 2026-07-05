import { Badge } from "@/components/ui/badge";
import {
  Activity,
  AlertTriangle,
  CheckCircle2,
  Clock,
  Loader2,
  RotateCcw,
  XCircle,
  Zap,
} from "lucide-react";
import type {
  DeploymentStatus,
  EnvironmentStatus,
  EnvironmentType,
  Role,
} from "@/lib/types";

export function DeploymentStatusBadge({ status }: { status: DeploymentStatus }) {
  const map: Record<
    DeploymentStatus,
    { label: string; variant: "success" | "info" | "warning" | "destructive" | "muted"; Icon: typeof Activity }
  > = {
    PENDING: { label: "Pending", variant: "warning", Icon: Clock },
    IN_PROGRESS: { label: "In progress", variant: "info", Icon: Loader2 },
    SUCCESS: { label: "Success", variant: "success", Icon: CheckCircle2 },
    FAILED: { label: "Failed", variant: "destructive", Icon: XCircle },
    ROLLED_BACK: { label: "Rolled back", variant: "muted", Icon: RotateCcw },
  };
  const cfg = map[status];
  return (
    <Badge variant={cfg.variant}>
      <cfg.Icon
        className={`h-3 w-3 ${status === "IN_PROGRESS" ? "animate-spin" : ""}`}
      />
      {cfg.label}
    </Badge>
  );
}

export function EnvironmentHealthBadge({ status }: { status: EnvironmentStatus }) {
  const map: Record<
    EnvironmentStatus,
    { label: string; variant: "success" | "warning" | "destructive"; Icon: typeof Activity }
  > = {
    HEALTHY: { label: "Healthy", variant: "success", Icon: Activity },
    DEGRADED: { label: "Degraded", variant: "warning", Icon: AlertTriangle },
    DOWN: { label: "Down", variant: "destructive", Icon: XCircle },
  };
  const cfg = map[status];
  return (
    <Badge variant={cfg.variant}>
      <cfg.Icon className="h-3 w-3" />
      {cfg.label}
    </Badge>
  );
}

export function EnvironmentTypeBadge({ type }: { type: EnvironmentType }) {
  const map: Record<EnvironmentType, "info" | "warning" | "destructive"> = {
    DEV: "info",
    STAGING: "warning",
    PROD: "destructive",
  };
  return (
    <Badge variant={map[type]}>
      <Zap className="h-3 w-3" />
      {type}
    </Badge>
  );
}

export function RoleBadge({ role }: { role: Role }) {
  const map: Record<Role, "default" | "info" | "muted"> = {
    ADMIN: "default",
    DEVELOPER: "info",
    VIEWER: "muted",
  };
  return <Badge variant={map[role]}>{role}</Badge>;
}

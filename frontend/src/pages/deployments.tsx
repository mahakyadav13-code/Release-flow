import { FormEvent, useCallback, useEffect, useMemo, useState } from "react";
import { useOutletContext } from "react-router-dom";
import { Plus, RefreshCcw } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import {
  Dialog,
  DialogClose,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { Textarea } from "@/components/ui/textarea";
import { PipelineCard } from "@/components/pipeline-card";
import { useToast } from "@/components/ui/toast";
import { api, extractErrorMessage } from "@/lib/api";
import { useAuth } from "@/lib/auth-context";
import type {
  DeploymentResponseDTO,
  DeploymentStatus,
  EnvironmentDTO,
  Page,
} from "@/lib/types";
import type { ShellOutletContext } from "@/components/layout/app-shell";

const STATUS_OPTIONS: ("ALL" | DeploymentStatus)[] = [
  "ALL",
  "PENDING",
  "IN_PROGRESS",
  "SUCCESS",
  "FAILED",
  "ROLLED_BACK",
];

export default function DeploymentsPage() {
  const { search } = useOutletContext<ShellOutletContext>();
  const { hasRole } = useAuth();
  const toast = useToast();
  const canMutate = hasRole("ADMIN", "DEVELOPER");

  const [items, setItems] = useState<DeploymentResponseDTO[]>([]);
  const [environments, setEnvironments] = useState<EnvironmentDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState<"ALL" | DeploymentStatus>(
    "ALL"
  );
  const [envFilter, setEnvFilter] = useState<string>("ALL");
  const [open, setOpen] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [depRes, envRes] = await Promise.all([
        api.get<Page<DeploymentResponseDTO>>("/deployments", {
          params: {
            page: 0,
            size: 50,
            sort: "createdAt,desc",
            ...(statusFilter !== "ALL" ? { status: statusFilter } : {}),
            ...(envFilter !== "ALL" ? { environmentId: envFilter } : {}),
          },
        }),
        api.get<Page<EnvironmentDTO>>("/environments", {
          params: { size: 100 },
        }),
      ]);
      setItems(depRes.data.content);
      setEnvironments(envRes.data.content);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [statusFilter, envFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  const filtered = useMemo(() => {
    if (!search) return items;
    const q = search.toLowerCase();
    return items.filter(
      (d) =>
        d.serviceName.toLowerCase().includes(q) ||
        d.version.toLowerCase().includes(q) ||
        (d.commitSha?.toLowerCase().includes(q) ?? false) ||
        (d.environmentName?.toLowerCase().includes(q) ?? false)
    );
  }, [items, search]);

  async function advance(id: string) {
    const current = items.find((i) => i.id === id);
    if (!current) return;
    const next: DeploymentStatus =
      current.status === "PENDING" ? "IN_PROGRESS" : "SUCCESS";
    try {
      await api.put(`/deployments/${id}/status`, { status: next });
      toast.success(
        next === "IN_PROGRESS" ? "Deployment started" : "Deployment succeeded",
        `${current.serviceName} v${current.version}`
      );
      await load();
    } catch (err) {
      const message = extractErrorMessage(err);
      setError(message);
      toast.error("Couldn't update status", message);
    }
  }

  async function rollback(id: string) {
    const current = items.find((i) => i.id === id);
    try {
      await api.post(`/deployments/${id}/rollback`);
      toast.success(
        "Rollback created",
        current ? `${current.serviceName} v${current.version}` : undefined
      );
      await load();
    } catch (err) {
      const message = extractErrorMessage(err);
      setError(message);
      toast.error("Rollback failed", message);
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Deployments</h1>
          <p className="text-sm text-muted-foreground">
            Trigger, monitor, and roll back release pipelines
          </p>
        </div>

        <div className="flex items-center gap-2">
          <Button variant="outline" size="sm" onClick={load}>
            <RefreshCcw className="h-4 w-4" />
            Refresh
          </Button>
          {canMutate && environments.length > 0 && (
            <Dialog open={open} onOpenChange={setOpen}>
              <DialogTrigger asChild>
                <Button>
                  <Plus className="h-4 w-4" />
                  New deployment
                </Button>
              </DialogTrigger>
              <NewDeploymentDialog
                environments={environments}
                onCreated={() => {
                  setOpen(false);
                  toast.success("Deployment triggered");
                  void load();
                }}
              />
            </Dialog>
          )}
        </div>
      </div>

      <Card>
        <CardHeader className="flex-row items-end justify-between gap-3">
          <div>
            <CardTitle>Filters</CardTitle>
            <CardDescription>Refine the deployment list</CardDescription>
          </div>
          <div className="flex flex-wrap items-end gap-3">
            <div className="w-48 space-y-1">
              <Label className="text-[11px] uppercase tracking-wider text-muted-foreground">
                Status
              </Label>
              <Select
                value={statusFilter}
                onValueChange={(v) =>
                  setStatusFilter(v as "ALL" | DeploymentStatus)
                }
              >
                <SelectTrigger>
                  <SelectValue placeholder="All statuses" />
                </SelectTrigger>
                <SelectContent>
                  {STATUS_OPTIONS.map((s) => (
                    <SelectItem key={s} value={s}>
                      {s === "ALL" ? "All statuses" : s.replace("_", " ")}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <div className="w-56 space-y-1">
              <Label className="text-[11px] uppercase tracking-wider text-muted-foreground">
                Environment
              </Label>
              <Select value={envFilter} onValueChange={setEnvFilter}>
                <SelectTrigger>
                  <SelectValue placeholder="All environments" />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="ALL">All environments</SelectItem>
                  {environments.map((e) => (
                    <SelectItem key={e.id} value={e.id}>
                      {e.name} · {e.type}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
          </div>
        </CardHeader>
      </Card>

      {error && (
        <div className="flex items-center justify-between gap-3 rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">
          <span>{error}</span>
          <Button size="sm" variant="outline" onClick={load}>
            <RefreshCcw className="h-3.5 w-3.5" />
            Retry
          </Button>
        </div>
      )}

      {loading ? (
        <div className="space-y-3">
          {Array.from({ length: 4 }).map((_, i) => (
            <Skeleton key={i} className="h-32" />
          ))}
        </div>
      ) : filtered.length === 0 ? (
        <Card>
          <CardContent className="p-10 text-center text-sm text-muted-foreground">
            No deployments match your filters.
          </CardContent>
        </Card>
      ) : (
        <div className="space-y-3">
          {filtered.map((d) => (
            <PipelineCard
              key={d.id}
              deployment={d}
              canMutate={canMutate}
              onAdvance={advance}
              onRollback={rollback}
            />
          ))}
        </div>
      )}
    </div>
  );
}

function NewDeploymentDialog({
  environments,
  onCreated,
}: {
  environments: EnvironmentDTO[];
  onCreated: () => void;
}) {
  const [form, setForm] = useState({
    environmentId: environments[0]?.id ?? "",
    serviceName: "",
    version: "",
    commitSha: "",
    notes: "",
  });
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await api.post("/deployments", {
        environmentId: form.environmentId,
        serviceName: form.serviceName,
        version: form.version,
        commitSha: form.commitSha || null,
        notes: form.notes || null,
      });
      onCreated();
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <DialogContent className="sm:max-w-md">
      <DialogHeader>
        <DialogTitle>Trigger a new deployment</DialogTitle>
        <DialogDescription>
          Starts in PENDING. Promote to IN_PROGRESS, then mark SUCCESS or
          FAILED.
        </DialogDescription>
      </DialogHeader>
      <form onSubmit={onSubmit} className="space-y-3">
        <div className="space-y-1.5">
          <Label>Environment</Label>
          <Select
            value={form.environmentId}
            onValueChange={(v) => setForm((p) => ({ ...p, environmentId: v }))}
          >
            <SelectTrigger>
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              {environments.map((e) => (
                <SelectItem key={e.id} value={e.id}>
                  {e.name} · {e.type}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <div className="space-y-1.5">
          <Label>Service name</Label>
          <Input
            required
            value={form.serviceName}
            onChange={(e) =>
              setForm((p) => ({ ...p, serviceName: e.target.value }))
            }
          />
        </div>
        <div className="grid grid-cols-2 gap-3">
          <div className="space-y-1.5">
            <Label>Version</Label>
            <Input
              required
              value={form.version}
              onChange={(e) =>
                setForm((p) => ({ ...p, version: e.target.value }))
              }
            />
          </div>
          <div className="space-y-1.5">
            <Label>Commit SHA</Label>
            <Input
              value={form.commitSha}
              onChange={(e) =>
                setForm((p) => ({ ...p, commitSha: e.target.value }))
              }
            />
          </div>
        </div>
        <div className="space-y-1.5">
          <Label>Notes</Label>
          <Textarea
            value={form.notes}
            onChange={(e) => setForm((p) => ({ ...p, notes: e.target.value }))}
          />
        </div>
        {error && (
          <p className="rounded-md border border-destructive/30 bg-destructive/10 p-2 text-sm text-destructive">
            {error}
          </p>
        )}
        <DialogFooter>
          <DialogClose asChild>
            <Button type="button" variant="outline">
              Cancel
            </Button>
          </DialogClose>
          <Button type="submit" disabled={submitting}>
            Trigger
          </Button>
        </DialogFooter>
      </form>
    </DialogContent>
  );
}

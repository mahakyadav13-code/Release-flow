import { FormEvent, useCallback, useEffect, useMemo, useState } from "react";
import { useOutletContext } from "react-router-dom";
import { Plus, RefreshCcw, Trash2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Skeleton } from "@/components/ui/skeleton";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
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
import {
  EnvironmentHealthBadge,
  EnvironmentTypeBadge,
} from "@/components/status-badges";
import { useToast } from "@/components/ui/toast";
import { api, extractErrorMessage } from "@/lib/api";
import { useAuth } from "@/lib/auth-context";
import type {
  EnvironmentDTO,
  EnvironmentStatus,
  EnvironmentType,
  Page,
} from "@/lib/types";
import type { ShellOutletContext } from "@/components/layout/app-shell";

type SortKey = "name" | "type" | "status" | "createdAt";

export default function EnvironmentsPage() {
  const { search } = useOutletContext<ShellOutletContext>();
  const { hasRole } = useAuth();
  const toast = useToast();
  const canMutate = hasRole("ADMIN", "DEVELOPER");
  const canDelete = hasRole("ADMIN");

  const [items, setItems] = useState<EnvironmentDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [open, setOpen] = useState(false);
  const [sort, setSort] = useState<{ key: SortKey; dir: "asc" | "desc" }>({
    key: "createdAt",
    dir: "desc",
  });

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const { data } = await api.get<Page<EnvironmentDTO>>("/environments", {
        params: { size: 100, sort: "createdAt,desc" },
      });
      setItems(data.content);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  const filteredSorted = useMemo(() => {
    const q = search.toLowerCase();
    const filtered = q
      ? items.filter(
          (e) =>
            e.name.toLowerCase().includes(q) ||
            e.type.toLowerCase().includes(q) ||
            (e.endpointUrl?.toLowerCase().includes(q) ?? false)
        )
      : items.slice();
    filtered.sort((a, b) => {
      const av = a[sort.key];
      const bv = b[sort.key];
      const cmp = String(av).localeCompare(String(bv));
      return sort.dir === "asc" ? cmp : -cmp;
    });
    return filtered;
  }, [items, search, sort]);

  function toggleSort(key: SortKey) {
    setSort((prev) =>
      prev.key === key
        ? { key, dir: prev.dir === "asc" ? "desc" : "asc" }
        : { key, dir: "asc" }
    );
  }

  async function changeStatus(id: string, status: EnvironmentStatus) {
    try {
      await api.put(`/environments/${id}/status`, { status });
      toast.success("Health updated", `Set to ${status}`);
      await load();
    } catch (err) {
      const m = extractErrorMessage(err);
      setError(m);
      toast.error("Couldn't update status", m);
    }
  }

  async function remove(id: string) {
    if (!confirm("Delete this environment? This cannot be undone.")) return;
    try {
      await api.delete(`/environments/${id}`);
      toast.success("Environment deleted");
      await load();
    } catch (err) {
      const m = extractErrorMessage(err);
      setError(m);
      toast.error("Couldn't delete environment", m);
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">
            Environments
          </h1>
          <p className="text-sm text-muted-foreground">
            DEV, STAGING, and PROD targets — health is reported per environment
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button variant="outline" size="sm" onClick={load}>
            <RefreshCcw className="h-4 w-4" />
            Refresh
          </Button>
          {canMutate && (
            <Dialog open={open} onOpenChange={setOpen}>
              <DialogTrigger asChild>
                <Button>
                  <Plus className="h-4 w-4" />
                  New environment
                </Button>
              </DialogTrigger>
              <NewEnvironmentDialog
                onCreated={() => {
                  setOpen(false);
                  toast.success("Environment created");
                  void load();
                }}
              />
            </Dialog>
          )}
        </div>
      </div>

      {error && (
        <div className="flex items-center justify-between gap-3 rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">
          <span>{error}</span>
          <Button size="sm" variant="outline" onClick={load}>
            <RefreshCcw className="h-3.5 w-3.5" />
            Retry
          </Button>
        </div>
      )}

      <Card>
        <CardHeader>
          <CardTitle>All environments</CardTitle>
          <CardDescription>
            {filteredSorted.length} of {items.length} shown
          </CardDescription>
        </CardHeader>
        <CardContent className="px-0">
          {loading ? (
            <div className="space-y-2 px-5 pb-5">
              {Array.from({ length: 4 }).map((_, i) => (
                <Skeleton key={i} className="h-10" />
              ))}
            </div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead
                    className="cursor-pointer select-none"
                    onClick={() => toggleSort("name")}
                  >
                    Name
                  </TableHead>
                  <TableHead
                    className="cursor-pointer select-none"
                    onClick={() => toggleSort("type")}
                  >
                    Type
                  </TableHead>
                  <TableHead
                    className="cursor-pointer select-none"
                    onClick={() => toggleSort("status")}
                  >
                    Health
                  </TableHead>
                  <TableHead>Endpoint</TableHead>
                  <TableHead
                    className="cursor-pointer select-none"
                    onClick={() => toggleSort("createdAt")}
                  >
                    Created
                  </TableHead>
                  <TableHead className="w-44 text-right">Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {filteredSorted.map((env) => (
                  <TableRow key={env.id}>
                    <TableCell className="font-medium">{env.name}</TableCell>
                    <TableCell>
                      <EnvironmentTypeBadge type={env.type} />
                    </TableCell>
                    <TableCell>
                      <EnvironmentHealthBadge status={env.status} />
                    </TableCell>
                    <TableCell className="max-w-[260px] truncate text-xs text-muted-foreground">
                      {env.endpointUrl ?? "—"}
                    </TableCell>
                    <TableCell className="text-xs text-muted-foreground">
                      {new Date(env.createdAt).toLocaleString()}
                    </TableCell>
                    <TableCell className="text-right">
                      <div className="flex items-center justify-end gap-2">
                        {canMutate && (
                          <Select
                            value={env.status}
                            onValueChange={(v) =>
                              changeStatus(env.id, v as EnvironmentStatus)
                            }
                          >
                            <SelectTrigger className="h-8 w-32 text-xs">
                              <SelectValue />
                            </SelectTrigger>
                            <SelectContent>
                              {(
                                [
                                  "HEALTHY",
                                  "DEGRADED",
                                  "DOWN",
                                ] as EnvironmentStatus[]
                              ).map((s) => (
                                <SelectItem key={s} value={s}>
                                  {s}
                                </SelectItem>
                              ))}
                            </SelectContent>
                          </Select>
                        )}
                        {canDelete && (
                          <Button
                            size="icon"
                            variant="ghost"
                            onClick={() => remove(env.id)}
                            aria-label="Delete environment"
                          >
                            <Trash2 className="h-4 w-4 text-destructive" />
                          </Button>
                        )}
                      </div>
                    </TableCell>
                  </TableRow>
                ))}
                {filteredSorted.length === 0 && (
                  <TableRow>
                    <TableCell
                      colSpan={6}
                      className="h-24 text-center text-sm text-muted-foreground"
                    >
                      No environments yet.
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

function NewEnvironmentDialog({ onCreated }: { onCreated: () => void }) {
  const [form, setForm] = useState({
    name: "",
    type: "DEV" as EnvironmentType,
    status: "HEALTHY" as EnvironmentStatus,
    endpointUrl: "",
  });
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await api.post("/environments", {
        name: form.name,
        type: form.type,
        status: form.status,
        endpointUrl: form.endpointUrl || null,
      });
      onCreated();
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <DialogContent>
      <DialogHeader>
        <DialogTitle>Create environment</DialogTitle>
        <DialogDescription>
          Names must be unique within your organization.
        </DialogDescription>
      </DialogHeader>
      <form onSubmit={onSubmit} className="space-y-3">
        <div className="space-y-1.5">
          <Label>Name</Label>
          <Input
            required
            value={form.name}
            onChange={(e) => setForm((p) => ({ ...p, name: e.target.value }))}
          />
        </div>
        <div className="grid grid-cols-2 gap-3">
          <div className="space-y-1.5">
            <Label>Type</Label>
            <Select
              value={form.type}
              onValueChange={(v) =>
                setForm((p) => ({ ...p, type: v as EnvironmentType }))
              }
            >
              <SelectTrigger>
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {(["DEV", "STAGING", "PROD"] as EnvironmentType[]).map((t) => (
                  <SelectItem key={t} value={t}>
                    {t}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
          <div className="space-y-1.5">
            <Label>Initial health</Label>
            <Select
              value={form.status}
              onValueChange={(v) =>
                setForm((p) => ({ ...p, status: v as EnvironmentStatus }))
              }
            >
              <SelectTrigger>
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {(["HEALTHY", "DEGRADED", "DOWN"] as EnvironmentStatus[]).map(
                  (s) => (
                    <SelectItem key={s} value={s}>
                      {s}
                    </SelectItem>
                  )
                )}
              </SelectContent>
            </Select>
          </div>
        </div>
        <div className="space-y-1.5">
          <Label>Endpoint URL (optional)</Label>
          <Input
            type="url"
            value={form.endpointUrl}
            onChange={(e) =>
              setForm((p) => ({ ...p, endpointUrl: e.target.value }))
            }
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
            Create
          </Button>
        </DialogFooter>
      </form>
    </DialogContent>
  );
}

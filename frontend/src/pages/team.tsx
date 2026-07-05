import { FormEvent, useCallback, useEffect, useMemo, useState } from "react";
import { useOutletContext } from "react-router-dom";
import { Plus, RefreshCcw, Trash2 } from "lucide-react";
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
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { RoleBadge } from "@/components/status-badges";
import { Badge } from "@/components/ui/badge";
import { useToast } from "@/components/ui/toast";
import { api, extractErrorMessage } from "@/lib/api";
import { useAuth } from "@/lib/auth-context";
import type { Page, Role, UserDTO } from "@/lib/types";
import type { ShellOutletContext } from "@/components/layout/app-shell";

const ROLES: Role[] = ["ADMIN", "DEVELOPER", "VIEWER"];

export default function TeamPage() {
  const { search } = useOutletContext<ShellOutletContext>();
  const { profile } = useAuth();
  const toast = useToast();

  const [items, setItems] = useState<UserDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [open, setOpen] = useState(false);
  const [roleFilter, setRoleFilter] = useState<"ALL" | Role>("ALL");

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const { data } = await api.get<Page<UserDTO>>("/users", {
        params: {
          size: 100,
          sort: "createdAt,asc",
          ...(roleFilter !== "ALL" ? { role: roleFilter } : {}),
        },
      });
      setItems(data.content);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [roleFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  const filtered = useMemo(() => {
    if (!search) return items;
    const q = search.toLowerCase();
    return items.filter(
      (u) =>
        u.fullName.toLowerCase().includes(q) ||
        u.email.toLowerCase().includes(q) ||
        u.role.toLowerCase().includes(q)
    );
  }, [items, search]);

  async function changeRole(user: UserDTO, role: Role) {
    if (user.role === role) return;
    try {
      await api.put(`/users/${user.id}/role`, { role });
      toast.success("Role updated", `${user.fullName} is now ${role}`);
      await load();
    } catch (err) {
      toast.error("Couldn't update role", extractErrorMessage(err));
    }
  }

  async function toggleStatus(user: UserDTO) {
    const next = !user.enabled;
    try {
      await api.put(`/users/${user.id}/status`, { enabled: next });
      toast.success(
        next ? "User activated" : "User deactivated",
        `${user.fullName} is now ${next ? "active" : "deactivated"}`
      );
      await load();
    } catch (err) {
      toast.error("Couldn't change status", extractErrorMessage(err));
    }
  }

  async function remove(user: UserDTO) {
    if (
      !confirm(
        `Delete ${user.fullName} (${user.email})? This cannot be undone.`
      )
    )
      return;
    try {
      await api.delete(`/users/${user.id}`);
      toast.success("User deleted", `${user.fullName} removed from the team`);
      await load();
    } catch (err) {
      toast.error("Couldn't delete user", extractErrorMessage(err));
    }
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight">Team</h1>
          <p className="text-sm text-muted-foreground">
            Manage who has access to your organization
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button variant="outline" size="sm" onClick={load}>
            <RefreshCcw className="h-4 w-4" />
            Refresh
          </Button>
          <Dialog open={open} onOpenChange={setOpen}>
            <DialogTrigger asChild>
              <Button>
                <Plus className="h-4 w-4" />
                Add user
              </Button>
            </DialogTrigger>
            <NewUserDialog
              onCreated={() => {
                setOpen(false);
                void load();
              }}
            />
          </Dialog>
        </div>
      </div>

      <Card>
        <CardHeader className="flex-row items-end justify-between gap-3">
          <div>
            <CardTitle>Members</CardTitle>
            <CardDescription>
              {filtered.length} of {items.length} shown
            </CardDescription>
          </div>
          <div className="w-44 space-y-1">
            <Label className="text-[11px] uppercase tracking-wider text-muted-foreground">
              Filter by role
            </Label>
            <Select
              value={roleFilter}
              onValueChange={(v) => setRoleFilter(v as "ALL" | Role)}
            >
              <SelectTrigger>
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">All roles</SelectItem>
                {ROLES.map((r) => (
                  <SelectItem key={r} value={r}>
                    {r}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
        </CardHeader>

        {error && (
          <div className="mx-5 mb-3 rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">
            {error}
            <Button
              size="sm"
              variant="outline"
              className="ml-3"
              onClick={load}
            >
              Retry
            </Button>
          </div>
        )}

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
                  <TableHead>Name</TableHead>
                  <TableHead>Email</TableHead>
                  <TableHead>Role</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead>Joined</TableHead>
                  <TableHead className="w-56 text-right">Actions</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {filtered.map((u) => {
                  const isSelf = u.id === profile?.userId;
                  return (
                    <TableRow key={u.id}>
                      <TableCell className="font-medium">
                        {u.fullName}
                        {isSelf && (
                          <Badge variant="outline" className="ml-2">
                            You
                          </Badge>
                        )}
                      </TableCell>
                      <TableCell className="text-xs text-muted-foreground">
                        {u.email}
                      </TableCell>
                      <TableCell>
                        <RoleBadge role={u.role} />
                      </TableCell>
                      <TableCell>
                        {u.enabled ? (
                          <Badge variant="success">Active</Badge>
                        ) : (
                          <Badge variant="muted">Deactivated</Badge>
                        )}
                      </TableCell>
                      <TableCell className="text-xs text-muted-foreground">
                        {new Date(u.createdAt).toLocaleDateString()}
                      </TableCell>
                      <TableCell className="text-right">
                        <div className="flex items-center justify-end gap-2">
                          <Select
                            value={u.role}
                            onValueChange={(v) => changeRole(u, v as Role)}
                            disabled={isSelf}
                          >
                            <SelectTrigger className="h-8 w-32 text-xs">
                              <SelectValue />
                            </SelectTrigger>
                            <SelectContent>
                              {ROLES.map((r) => (
                                <SelectItem key={r} value={r}>
                                  {r}
                                </SelectItem>
                              ))}
                            </SelectContent>
                          </Select>
                          <Button
                            size="sm"
                            variant="outline"
                            onClick={() => toggleStatus(u)}
                            disabled={isSelf}
                          >
                            {u.enabled ? "Deactivate" : "Activate"}
                          </Button>
                          <Button
                            size="icon"
                            variant="ghost"
                            onClick={() => remove(u)}
                            disabled={isSelf}
                            aria-label="Delete user"
                          >
                            <Trash2 className="h-4 w-4 text-destructive" />
                          </Button>
                        </div>
                      </TableCell>
                    </TableRow>
                  );
                })}
                {filtered.length === 0 && (
                  <TableRow>
                    <TableCell
                      colSpan={6}
                      className="h-24 text-center text-sm text-muted-foreground"
                    >
                      No team members match your filters.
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

function NewUserDialog({ onCreated }: { onCreated: () => void }) {
  const toast = useToast();
  const [form, setForm] = useState({
    fullName: "",
    email: "",
    password: "",
    role: "DEVELOPER" as Role,
  });
  const [submitting, setSubmitting] = useState(false);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setSubmitting(true);
    try {
      await api.post("/users", form);
      toast.success("User added", `${form.fullName} can now sign in`);
      onCreated();
    } catch (err) {
      toast.error("Couldn't add user", extractErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <DialogContent className="sm:max-w-md">
      <DialogHeader>
        <DialogTitle>Add team member</DialogTitle>
        <DialogDescription>
          The new user will join your organization with the role you select.
        </DialogDescription>
      </DialogHeader>
      <form onSubmit={onSubmit} className="space-y-3">
        <div className="space-y-1.5">
          <Label>Full name</Label>
          <Input
            required
            value={form.fullName}
            onChange={(e) =>
              setForm((p) => ({ ...p, fullName: e.target.value }))
            }
          />
        </div>
        <div className="space-y-1.5">
          <Label>Email</Label>
          <Input
            type="email"
            required
            value={form.email}
            onChange={(e) => setForm((p) => ({ ...p, email: e.target.value }))}
          />
        </div>
        <div className="space-y-1.5">
          <Label>Temporary password (min 8 chars)</Label>
          <Input
            type="password"
            required
            minLength={8}
            value={form.password}
            onChange={(e) =>
              setForm((p) => ({ ...p, password: e.target.value }))
            }
          />
        </div>
        <div className="space-y-1.5">
          <Label>Role</Label>
          <Select
            value={form.role}
            onValueChange={(v) => setForm((p) => ({ ...p, role: v as Role }))}
          >
            <SelectTrigger>
              <SelectValue />
            </SelectTrigger>
            <SelectContent>
              {ROLES.map((r) => (
                <SelectItem key={r} value={r}>
                  {r}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <DialogFooter>
          <DialogClose asChild>
            <Button type="button" variant="outline">
              Cancel
            </Button>
          </DialogClose>
          <Button type="submit" disabled={submitting}>
            Add
          </Button>
        </DialogFooter>
      </form>
    </DialogContent>
  );
}

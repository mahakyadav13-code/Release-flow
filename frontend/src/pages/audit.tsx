import { useCallback, useEffect, useMemo, useState } from "react";
import { useOutletContext } from "react-router-dom";
import { Skeleton } from "@/components/ui/skeleton";
import { Button } from "@/components/ui/button";
import { Label } from "@/components/ui/label";
import { Input } from "@/components/ui/input";
import { Badge } from "@/components/ui/badge";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { api, extractErrorMessage } from "@/lib/api";
import type { AuditAction, AuditLogDTO, Page } from "@/lib/types";
import type { ShellOutletContext } from "@/components/layout/app-shell";

const ACTIONS: ("ALL" | AuditAction)[] = [
  "ALL",
  "USER_REGISTERED",
  "USER_LOGGED_IN",
  "USER_CREATED",
  "USER_UPDATED",
  "USER_DELETED",
  "ORGANIZATION_CREATED",
  "ORGANIZATION_UPDATED",
  "ENVIRONMENT_CREATED",
  "ENVIRONMENT_UPDATED",
  "ENVIRONMENT_DELETED",
  "STATUS_CHANGED",
  "DEPLOY_TRIGGERED",
  "DEPLOY_STATUS_CHANGED",
  "DEPLOY_SUCCEEDED",
  "DEPLOY_FAILED",
  "ROLLBACK_TRIGGERED",
];

export default function AuditPage() {
  const { search } = useOutletContext<ShellOutletContext>();
  const [items, setItems] = useState<AuditLogDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [actionFilter, setActionFilter] = useState<"ALL" | AuditAction>("ALL");
  const [userFilter, setUserFilter] = useState("");
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const { data } = await api.get<Page<AuditLogDTO>>("/audit", {
        params: {
          page,
          size: 25,
          sort: "createdAt,desc",
          ...(actionFilter !== "ALL" ? { action: actionFilter } : {}),
          ...(userFilter ? { user_id: userFilter } : {}),
        },
      });
      setItems(data.content);
      setTotalPages(data.totalPages);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [page, actionFilter, userFilter]);

  useEffect(() => {
    void load();
  }, [load]);

  const filtered = useMemo(() => {
    if (!search) return items;
    const q = search.toLowerCase();
    return items.filter(
      (a) =>
        a.action.toLowerCase().includes(q) ||
        (a.targetType?.toLowerCase().includes(q) ?? false) ||
        (a.targetId?.toLowerCase().includes(q) ?? false) ||
        (a.metadata?.toLowerCase().includes(q) ?? false)
    );
  }, [items, search]);

  return (
    <div className="space-y-5">
      <div>
        <h1 className="text-2xl font-semibold tracking-tight">Audit log</h1>
        <p className="text-sm text-muted-foreground">
          Append-only record of every change made in your organization
        </p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Filters</CardTitle>
          <CardDescription>Tenant-scoped queries</CardDescription>
        </CardHeader>
        <CardContent className="grid grid-cols-1 gap-3 sm:grid-cols-3">
          <div className="space-y-1.5">
            <Label className="text-[11px] uppercase tracking-wider text-muted-foreground">
              Action
            </Label>
            <Select
              value={actionFilter}
              onValueChange={(v) => {
                setPage(0);
                setActionFilter(v as "ALL" | AuditAction);
              }}
            >
              <SelectTrigger>
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {ACTIONS.map((a) => (
                  <SelectItem key={a} value={a}>
                    {a === "ALL" ? "All actions" : a.replaceAll("_", " ")}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </div>
          <div className="space-y-1.5 sm:col-span-2">
            <Label className="text-[11px] uppercase tracking-wider text-muted-foreground">
              User ID
            </Label>
            <Input
              placeholder="Optional UUID"
              value={userFilter}
              onChange={(e) => {
                setPage(0);
                setUserFilter(e.target.value.trim());
              }}
            />
          </div>
        </CardContent>
      </Card>

      {error && (
        <div className="rounded-md border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">
          {error}
        </div>
      )}

      <Card>
        <CardHeader>
          <CardTitle>Events</CardTitle>
          <CardDescription>
            Page {page + 1} of {Math.max(totalPages, 1)}
          </CardDescription>
        </CardHeader>
        <CardContent className="px-0">
          {loading ? (
            <div className="space-y-2 px-5 pb-5">
              {Array.from({ length: 6 }).map((_, i) => (
                <Skeleton key={i} className="h-10" />
              ))}
            </div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead className="w-44">When</TableHead>
                  <TableHead>Action</TableHead>
                  <TableHead>Target</TableHead>
                  <TableHead>Metadata</TableHead>
                  <TableHead>User</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {filtered.map((row) => (
                  <TableRow key={row.id}>
                    <TableCell className="whitespace-nowrap text-xs text-muted-foreground">
                      {new Date(row.createdAt).toLocaleString()}
                    </TableCell>
                    <TableCell>
                      <Badge variant="outline">
                        {row.action.replaceAll("_", " ")}
                      </Badge>
                    </TableCell>
                    <TableCell className="text-xs">
                      <div>{row.targetType ?? "—"}</div>
                      {row.targetId && (
                        <div className="text-muted-foreground">
                          {row.targetId.slice(0, 8)}…
                        </div>
                      )}
                    </TableCell>
                    <TableCell className="max-w-[320px] truncate text-xs text-muted-foreground">
                      {row.metadata ?? "—"}
                    </TableCell>
                    <TableCell className="text-xs text-muted-foreground">
                      {row.userId?.slice(0, 8) ?? "—"}
                    </TableCell>
                  </TableRow>
                ))}
                {filtered.length === 0 && (
                  <TableRow>
                    <TableCell
                      colSpan={5}
                      className="h-24 text-center text-sm text-muted-foreground"
                    >
                      No audit entries match.
                    </TableCell>
                  </TableRow>
                )}
              </TableBody>
            </Table>
          )}
        </CardContent>
        <div className="flex items-center justify-between border-t border-border px-5 py-3">
          <Button
            variant="outline"
            size="sm"
            disabled={page === 0}
            onClick={() => setPage((p) => Math.max(0, p - 1))}
          >
            Previous
          </Button>
          <Button
            variant="outline"
            size="sm"
            disabled={page + 1 >= totalPages}
            onClick={() => setPage((p) => p + 1)}
          >
            Next
          </Button>
        </div>
      </Card>
    </div>
  );
}

import { NavLink, Link } from "react-router-dom";
import {
  Activity,
  ChevronLeft,
  ChevronRight,
  GitBranch,
  Layers,
  ScrollText,
  Users,
} from "lucide-react";
import { cn } from "@/lib/utils";
import { useAuth } from "@/lib/auth-context";
import type { Role } from "@/lib/types";

interface NavItem {
  to: string;
  label: string;
  Icon: typeof Activity;
  roles?: Role[];
}

const NAV: NavItem[] = [
  { to: "/dashboard", label: "Dashboard", Icon: Activity },
  { to: "/dashboard/deployments", label: "Deployments", Icon: GitBranch },
  { to: "/dashboard/environments", label: "Environments", Icon: Layers },
  { to: "/dashboard/team", label: "Team", Icon: Users, roles: ["ADMIN"] },
  {
    to: "/dashboard/audit",
    label: "Audit Log",
    Icon: ScrollText,
    roles: ["ADMIN"],
  },
];

export function Sidebar({
  collapsed,
  onToggle,
}: {
  collapsed: boolean;
  onToggle: () => void;
}) {
  const { hasRole, profile } = useAuth();

  return (
    <aside
      className={cn(
        "relative flex h-full shrink-0 flex-col border-r border-border bg-card transition-all duration-300",
        collapsed ? "w-[68px]" : "w-60"
      )}
    >
      <div className="flex h-14 items-center gap-2 border-b border-border px-4">
        <Link
          to="/"
          className="flex h-8 w-8 shrink-0 items-center justify-center rounded-md bg-gradient-to-br from-primary to-info text-sm font-bold text-primary-foreground"
          aria-label="Back to landing"
        >
          M
        </Link>
        {!collapsed && (
          <div className="min-w-0">
            <p className="truncate text-sm font-semibold leading-none">
              ReleaseFlow
            </p>
            <p className="truncate text-[11px] text-muted-foreground">
              {profile?.organizationSlug ?? "release-management"}
            </p>
          </div>
        )}
      </div>

      <nav className="flex-1 space-y-1 p-2">
        {NAV.filter(
          (item) => !item.roles || hasRole(...item.roles)
        ).map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.to === "/dashboard"}
            className={({ isActive }) =>
              cn(
                "group flex items-center gap-3 rounded-md px-3 py-2 text-sm font-medium transition-colors",
                isActive
                  ? "bg-primary/15 text-primary"
                  : "text-muted-foreground hover:bg-accent hover:text-foreground"
              )
            }
          >
            <item.Icon className="h-4 w-4 shrink-0" />
            {!collapsed && <span>{item.label}</span>}
          </NavLink>
        ))}
      </nav>

      <button
        type="button"
        onClick={onToggle}
        className="m-2 flex items-center justify-center rounded-md border border-border py-2 text-muted-foreground transition-colors hover:bg-accent hover:text-foreground"
        aria-label={collapsed ? "Expand sidebar" : "Collapse sidebar"}
      >
        {collapsed ? (
          <ChevronRight className="h-4 w-4" />
        ) : (
          <ChevronLeft className="h-4 w-4" />
        )}
      </button>
    </aside>
  );
}

import {
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
} from "recharts";
import type { DeploymentStatus } from "@/lib/types";

const COLORS: Record<DeploymentStatus, string> = {
  PENDING: "hsl(38 92% 50%)",
  IN_PROGRESS: "hsl(199 89% 48%)",
  SUCCESS: "hsl(142 71% 45%)",
  FAILED: "hsl(0 72% 51%)",
  ROLLED_BACK: "hsl(215 20% 55%)",
};

const ORDER: DeploymentStatus[] = [
  "SUCCESS",
  "IN_PROGRESS",
  "PENDING",
  "FAILED",
  "ROLLED_BACK",
];

export function DeploymentStatusChart({
  counts,
}: {
  counts: Partial<Record<DeploymentStatus, number>>;
}) {
  const data = ORDER.map((status) => ({
    name: status.replaceAll("_", " "),
    status,
    value: counts[status] ?? 0,
  })).filter((d) => d.value > 0);

  if (data.length === 0) {
    return (
      <div className="flex h-[260px] items-center justify-center text-sm text-muted-foreground">
        No deployments yet — trigger one to see the breakdown.
      </div>
    );
  }

  return (
    <ResponsiveContainer width="100%" height={260}>
      <PieChart>
        <Pie
          data={data}
          dataKey="value"
          nameKey="name"
          innerRadius={55}
          outerRadius={90}
          paddingAngle={2}
          stroke="hsl(var(--background))"
        >
          {data.map((entry) => (
            <Cell key={entry.status} fill={COLORS[entry.status]} />
          ))}
        </Pie>
        <Tooltip
          contentStyle={{
            background: "hsl(var(--card))",
            border: "1px solid hsl(var(--border))",
            borderRadius: 8,
            fontSize: 12,
          }}
          itemStyle={{ color: "hsl(var(--foreground))" }}
        />
        <Legend
          verticalAlign="bottom"
          iconType="circle"
          wrapperStyle={{ fontSize: 12 }}
        />
      </PieChart>
    </ResponsiveContainer>
  );
}

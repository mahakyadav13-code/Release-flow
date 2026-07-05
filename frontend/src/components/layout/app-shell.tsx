import { Outlet } from "react-router-dom";
import { useEffect, useState } from "react";
import { Sidebar } from "./sidebar";
import { Topbar } from "./topbar";

const STORAGE_KEY = "releaseflow.sidebar.collapsed";
const SEARCH_KEY = "releaseflow.search";

// One-time migration of legacy MiniARM UI-state keys. Runs once at module load.
(function migrateLegacyUiKeys() {
  if (typeof window === "undefined") return;
  try {
    const pairs: [string, string][] = [
      ["miniarm.sidebar.collapsed", STORAGE_KEY],
      ["miniarm.search", SEARCH_KEY],
    ];
    for (const [oldKey, newKey] of pairs) {
      const v = localStorage.getItem(oldKey);
      if (v !== null && localStorage.getItem(newKey) === null) {
        localStorage.setItem(newKey, v);
      }
      if (v !== null) localStorage.removeItem(oldKey);
    }
  } catch {
    // ignore
  }
})();

export function AppShell() {
  const [collapsed, setCollapsed] = useState<boolean>(() =>
    localStorage.getItem(STORAGE_KEY) === "1"
  );
  const [search, setSearch] = useState<string>(
    () => sessionStorage.getItem(SEARCH_KEY) ?? ""
  );

  useEffect(() => {
    localStorage.setItem(STORAGE_KEY, collapsed ? "1" : "0");
  }, [collapsed]);

  useEffect(() => {
    sessionStorage.setItem(SEARCH_KEY, search);
  }, [search]);

  return (
    <div className="flex h-screen w-screen overflow-hidden bg-background text-foreground">
      <Sidebar collapsed={collapsed} onToggle={() => setCollapsed((c) => !c)} />
      <div className="flex min-w-0 flex-1 flex-col">
        <Topbar search={search} onSearchChange={setSearch} />
        <main className="flex-1 overflow-y-auto p-6">
          <Outlet context={{ search }} />
        </main>
      </div>
    </div>
  );
}

export interface ShellOutletContext {
  search: string;
}

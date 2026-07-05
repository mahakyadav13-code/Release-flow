import { Rocket } from "lucide-react";

export function LandingFooter() {
  return (
    <footer className="border-t border-border/60 bg-background/60 backdrop-blur theme-transition">
      <div className="container flex flex-col items-center justify-between gap-3 py-6 text-xs text-muted-foreground sm:flex-row">
        <div className="flex items-center gap-2">
          <span className="flex h-6 w-6 items-center justify-center rounded-md bg-gradient-to-br from-primary to-info text-primary-foreground">
            <Rocket className="h-3 w-3" />
          </span>
          <span>ReleaseFlow v1.0</span>
        </div>
        <p className="text-center">
          Enterprise Release Management Platform · Created by{" "}
          <span className="text-foreground">Ashutosh Kushwah</span>
        </p>
      </div>
    </footer>
  );
}

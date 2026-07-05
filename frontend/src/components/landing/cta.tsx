import { Link } from "react-router-dom";
import { motion } from "framer-motion";
import { ArrowRight } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useAuth } from "@/lib/auth-context";

export function LandingCTA() {
  const { isAuthenticated } = useAuth();

  return (
    <section className="container pb-20 pt-4 md:pb-28">
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        whileInView={{ opacity: 1, y: 0 }}
        viewport={{ once: true, margin: "-80px" }}
        transition={{ duration: 0.4, ease: "easeOut" }}
        className="relative overflow-hidden rounded-2xl border border-border bg-gradient-to-br from-card to-card/40 p-8 text-center md:p-12"
      >
        <div className="pointer-events-none absolute -top-20 left-1/2 h-72 w-72 -translate-x-1/2 rounded-full bg-primary/15 blur-3xl" />
        <h3 className="text-2xl font-semibold tracking-tight md:text-3xl">
          Ready to take control of your releases?
        </h3>
        <p className="mx-auto mt-3 max-w-xl text-sm text-muted-foreground md:text-base">
          Spin up a tenant in under a minute. Your data, your environments, your
          audit trail.
        </p>
        <div className="mt-7 flex flex-col items-center justify-center gap-3 sm:flex-row">
          {isAuthenticated ? (
            <Button size="lg" asChild>
              <Link to="/dashboard">
                Open Dashboard
                <ArrowRight className="h-4 w-4" />
              </Link>
            </Button>
          ) : (
            <>
              <Button size="lg" asChild>
                <Link to="/register">
                  Get Started
                  <ArrowRight className="h-4 w-4" />
                </Link>
              </Button>
              <Button size="lg" variant="outline" asChild>
                <Link to="/login">I already have an account</Link>
              </Button>
            </>
          )}
        </div>
      </motion.div>
    </section>
  );
}

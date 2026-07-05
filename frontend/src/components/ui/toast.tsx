import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import { AnimatePresence, motion } from "framer-motion";
import { CheckCircle2, Info, Loader2, X, XCircle } from "lucide-react";
import { cn } from "@/lib/utils";

export type ToastVariant = "success" | "error" | "info" | "loading";

export interface Toast {
  id: string;
  title: string;
  description?: string;
  variant: ToastVariant;
  durationMs?: number;
}

interface ToastContextValue {
  push: (input: Omit<Toast, "id">) => string;
  dismiss: (id: string) => void;
  success: (title: string, description?: string) => string;
  error: (title: string, description?: string) => string;
  info: (title: string, description?: string) => string;
}

const ToastContext = createContext<ToastContextValue | undefined>(undefined);

const ICONS: Record<ToastVariant, typeof CheckCircle2> = {
  success: CheckCircle2,
  error: XCircle,
  info: Info,
  loading: Loader2,
};

const TONES: Record<ToastVariant, string> = {
  success: "border-success/40 text-success",
  error: "border-destructive/40 text-destructive",
  info: "border-info/40 text-info",
  loading: "border-primary/40 text-primary",
};

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([]);

  const dismiss = useCallback((id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const push = useCallback(
    (input: Omit<Toast, "id">) => {
      const id = `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;
      const duration = input.variant === "loading" ? Infinity : input.durationMs ?? 4500;
      setToasts((prev) => [...prev, { id, ...input }]);
      if (Number.isFinite(duration)) {
        setTimeout(() => dismiss(id), duration);
      }
      return id;
    },
    [dismiss]
  );

  const value = useMemo<ToastContextValue>(
    () => ({
      push,
      dismiss,
      success: (title, description) => push({ title, description, variant: "success" }),
      error: (title, description) => push({ title, description, variant: "error" }),
      info: (title, description) => push({ title, description, variant: "info" }),
    }),
    [push, dismiss]
  );

  return (
    <ToastContext.Provider value={value}>
      {children}
      <div className="pointer-events-none fixed right-4 top-4 z-[60] flex w-full max-w-sm flex-col gap-2">
        <AnimatePresence>
          {toasts.map((t) => {
            const Icon = ICONS[t.variant];
            return (
              <motion.div
                key={t.id}
                layout
                initial={{ opacity: 0, x: 24 }}
                animate={{ opacity: 1, x: 0 }}
                exit={{ opacity: 0, x: 24 }}
                transition={{ duration: 0.2 }}
                className={cn(
                  "pointer-events-auto flex items-start gap-3 rounded-lg border bg-card/95 p-3 shadow-lg backdrop-blur",
                  TONES[t.variant]
                )}
                role="status"
              >
                <Icon
                  className={cn(
                    "mt-0.5 h-4 w-4 shrink-0",
                    t.variant === "loading" && "animate-spin"
                  )}
                />
                <div className="min-w-0 flex-1">
                  <p className="text-sm font-medium text-foreground">{t.title}</p>
                  {t.description && (
                    <p className="mt-0.5 text-xs text-muted-foreground">
                      {t.description}
                    </p>
                  )}
                </div>
                <button
                  type="button"
                  onClick={() => dismiss(t.id)}
                  className="text-muted-foreground transition hover:text-foreground"
                  aria-label="Dismiss"
                >
                  <X className="h-3.5 w-3.5" />
                </button>
              </motion.div>
            );
          })}
        </AnimatePresence>
      </div>
    </ToastContext.Provider>
  );
}

export function useToast() {
  const ctx = useContext(ToastContext);
  if (!ctx) throw new Error("useToast must be used inside <ToastProvider>");
  return ctx;
}

/**
 * Convenience hook for screens that auto-dismiss the loading toast on completion.
 * Returns a function that wraps an async call.
 */
export function useAsyncToast() {
  const { push, dismiss, success, error } = useToast();
  return useCallback(
    async <T,>(
      action: Promise<T>,
      messages: { loading: string; success: string; error?: string }
    ): Promise<T> => {
      const id = push({ title: messages.loading, variant: "loading" });
      try {
        const result = await action;
        dismiss(id);
        success(messages.success);
        return result;
      } catch (err) {
        dismiss(id);
        const fallback = messages.error ?? "Something went wrong";
        const message =
          (err as { message?: string })?.message ?? fallback;
        error(messages.error ?? fallback, message);
        throw err;
      }
    },
    [push, dismiss, success, error]
  );
}

// Used by the API client so non-React code can also push toasts.
let externalPush: ToastContextValue["push"] | null = null;
export function _setExternalToastPush(fn: ToastContextValue["push"] | null) {
  externalPush = fn;
}
export function externalToast(input: Omit<Toast, "id">) {
  externalPush?.(input);
}

/** Bridge component that registers the toast push with the API client. */
export function ToastBridge() {
  const { push } = useToast();
  useEffect(() => {
    _setExternalToastPush(push);
    return () => _setExternalToastPush(null);
  }, [push]);
  return null;
}

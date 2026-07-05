/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** Optional API base URL override. See lib/api.ts for resolution rules. */
  readonly VITE_API_BASE_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}

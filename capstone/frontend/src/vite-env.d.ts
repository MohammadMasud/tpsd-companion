/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** Optional absolute or relative base URL for the API. Defaults to `/api`. */
  readonly VITE_API_BASE_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}

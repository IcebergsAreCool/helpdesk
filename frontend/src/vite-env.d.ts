/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** The release, such as 1.9.0-42-g3f9a2c1; the pipeline sets it for the build. */
  readonly VITE_APP_VERSION?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}

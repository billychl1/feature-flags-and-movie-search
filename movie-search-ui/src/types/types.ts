/**
 * Type definitions for the Movie Search UI domain.
 * Split kept minimal (single file) given project size; if it grows we can
 * promote to a /models directory and barrel export.
 */
export interface Movie {
  imdbID: string;
  Title: string;
  Year: string;
  Type: string;
  Poster: string;
}

export interface MovieSearchResponse {
  Search?: Movie[];
  totalResults?: string;
  Response: string;
  Error?: string;
}

// Shape of feature flags as consumed by this UI (subset / projection of backend model)
export interface FeatureFlags {
  dark_mode: boolean;
  maintenance_mode: boolean;
}

// Generic single flag structure (used by SSE + potential admin surfaces)
export interface FeatureFlag {
  key: string;
  enabled: boolean;
  description?: string;
  createdAt?: string;
}

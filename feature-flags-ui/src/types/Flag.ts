/**
 * Shared shape for a feature flag as consumed by the admin UI.
 * Mirrors the backend JSON contract; optional description keeps payloads small
 * when not needed. Additional metadata (timestamps, actor) could be added later
 * without breaking existing code if treated as optional.
 */
export interface Flag {
  key: string
  enabled: boolean
  description?: string
}
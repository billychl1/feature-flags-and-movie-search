// Consumer-side flag handling: HTTP bootstrap + SSE stream.
// LocalStorage fallback only for dark_mode; maintenance intentionally not cached.
import { ref } from 'vue'
import type { FeatureFlags } from '../types/types'

const flags = ref<FeatureFlags>({
  dark_mode: false,
  maintenance_mode: false
})

let flagsEventSource: EventSource | null = null

export function useFlags() {
  const fetchInitialFlags = async (): Promise<void> => {
    try {
      // Check localStorage first as fallback values
      const savedDarkMode = localStorage.getItem('dark_mode')
      if (savedDarkMode !== null) {
        flags.value.dark_mode = savedDarkMode === 'true'
      }

      // Use proxy path instead of direct cross-origin request
      const response = await fetch('/api/flags')

      if (response.ok) {
        const flagsData = await response.json()

        // Only handle object format: {dark_mode: true, maintenance_mode: false}
        if (typeof flagsData === 'object' && flagsData !== null && !Array.isArray(flagsData)) {
          Object.entries(flagsData).forEach(([key, enabled]) => {
            if (key in flags.value) {
              ;(flags.value as any)[key] = enabled
            }
          })
        }
      }
    } catch (err) {
      // Silent fallback to localStorage values
    }
  }

  const connectToFlags = (): void => {
    try {
      // Use proxy path for SSE - this connects to movie-search-service via nginx proxy
      flagsEventSource = new EventSource('/api/flags/stream')

      flagsEventSource.addEventListener('flags', (event: MessageEvent) => {
        try {
          const flagsData = JSON.parse(event.data)
          Object.keys(flagsData).forEach(key => {
            if (key in flags.value) {
              (flags.value as any)[key] = flagsData[key]
            }
          })
        } catch (err) {
          console.error('Failed to parse flag update:', err)
        }
      })

      flagsEventSource.onerror = (error: Event) => {
        console.error('Flag stream error:', error)
      }
    } catch (err) {
      console.error('Failed to connect to flag stream:', err)
    }
  }

  const disconnectFromFlags = (): void => {
    if (flagsEventSource) {
      flagsEventSource.close()
      flagsEventSource = null
    }
  }

  return {
    flags,
    fetchInitialFlags,
    connectToFlags,
    disconnectFromFlags
  }
}

// Flag CRUD composable for admin UI. Lean wrapper around REST endpoints.
// Could add optimistic UI updates; kept simple with full reload after each change.
import { ref } from 'vue'
import axios from 'axios'
import type { Flag } from '../types/Flag'

const flags = ref<Flag[]>([])

export function useFlags() {
  async function loadFlags(): Promise<void> {
    const resp = await axios.get<Flag[]>('/api/flags')
    flags.value = resp.data
  }

  async function addFlag(flag: { key: string; description?: string }) {
    await axios.post('/api/flags', flag)
    await loadFlags()
  }

  async function updateFlag(key: string, enabled: boolean, description?: string) {
    await axios.put(`/api/flags/${key}`, { key, enabled, description })
    await loadFlags()
  }

  async function toggleFlag(key: string, enabled: boolean) {
    if (enabled) {
      await axios.put(`/api/flags/${key}/disable`)
    } else {
      await axios.put(`/api/flags/${key}/enable`)
    } 
    await loadFlags()
  }

  async function deleteFlag(key: string) {
    await axios.delete(`/api/flags/${key}`)
    await loadFlags()
  }

  return { flags, loadFlags, addFlag, updateFlag, toggleFlag, deleteFlag }
}

<!--
  FlagList.vue
  Displays all feature flags and exposes inline edit / toggle / delete flows.
  Design notes:
    * Uses a computed-sorted copy so underlying reactive array order is untouched.
    * Keeps minimal local editing state (a shallow copy) to allow cancel without a refetch.
    * Defers persistence, fetching, and SSE/reactivity to the useFlags composable.
    * Table kept intentionally unstyled (framework-agnostic) for portability.
-->
<template>
  <div>
    <h2>Feature Flags</h2>
    <FlagForm @created="loadFlags" />

    <table>
      <thead>
        <tr>
          <th>Key</th>
          <th>Description</th>
          <th>Enabled</th>
          <th>Actions</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="flag in sortedFlags" :key="flag.key">
          <td>{{ flag.key }}</td>
          <td>{{ flag.description }}</td>
          <td>{{ flag.enabled ? 'ON' : 'OFF' }}</td>
          <td>
            <button @click="toggleFlag(flag.key, flag.enabled)">
              Toggle
            </button>
            <button @click="startEdit(flag)">Edit</button>
            <button @click="deleteFlag(flag.key)">
              Delete
            </button>
          </td>
        </tr>
      </tbody>
    </table>

    <div v-if="editing">
      <h3>Edit Flag "{{ editing.key }}"</h3>
      <input v-model="editing.description" placeholder="Description" />
      <label>
        Enabled:
        <input type="checkbox" v-model="editing.enabled" />
      </label>
      <button @click="saveEdit">Save</button>
      <button @click="cancelEdit">Cancel</button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useFlags } from '../composables/useFlags'
import type { Flag } from '../types/Flag'
import FlagForm from './FlagForm.vue'

const { flags, loadFlags, updateFlag, toggleFlag, deleteFlag } = useFlags()

const sortedFlags = computed(() => {
  return [...flags.value].sort((a, b) => a.key.localeCompare(b.key))
})

const editing = ref<Flag | null>(null)
const originalFlag = ref<Flag | null>(null)

function startEdit(flag: Flag) {
  // Create a deep copy to avoid mutating the original
  editing.value = { ...flag }
  originalFlag.value = { ...flag }
}

function saveEdit() {
  if (editing.value) {
    updateFlag(editing.value.key, editing.value.enabled, editing.value.description)
    editing.value = null
    originalFlag.value = null
  }
}

function cancelEdit() {
  editing.value = null
  originalFlag.value = null
}

onMounted(() => {
  loadFlags()
})
</script>

<!--
  FlagForm.vue
  Small uncontrolled-ish helper used to add a new feature flag.
  Keeps its own ephemeral inputs and delegates persistence to useFlags.
  Emitting a custom event is optional (left commented) because the parent can
  also observe reactive changes after the backend round-trip.
-->
<template>
  <div>
    <h3>Add New Flag</h3>
    <input v-model="key" placeholder="Key" />
    <input v-model="description" placeholder="Description" />
    <button @click="create">Create</button>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useFlags } from '../composables/useFlags'

const { addFlag } = useFlags()

const key = ref('')
const description = ref('')

function create() {
  if (!key.value) return
  addFlag({ key: key.value, description: description.value })
  key.value = ''
  description.value = ''
  // emit event if needed
}
</script>

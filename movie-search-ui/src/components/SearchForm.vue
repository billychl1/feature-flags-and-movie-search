<!--
  SearchForm.vue
  Controlled form component for entering the movie query.
  Emits update+submit events so parent can own all side-effects / async concerns.
-->
<template>
  <div class="search-section">
    <form @submit.prevent="onSubmit" class="search-form">
      <input
        :value="searchQuery"
        @input="updateSearchQuery"
        type="text"
        placeholder="Enter movie title..."
        class="search-input"
        :disabled="loading"
        required
      />
      <button
        type="submit"
        class="search-button"
        :disabled="loading || !searchQuery.trim()"
      >
        {{ loading ? 'Searching...' : 'Search' }}
      </button>
    </form>
  </div>
</template>

<script setup lang="ts">
interface Props {
  searchQuery: string
  loading: boolean
}

interface Emits {
  (e: 'update:searchQuery', value: string): void
  (e: 'search'): void
}

defineProps<Props>()
const emit = defineEmits<Emits>()

const updateSearchQuery = (event: Event) => {
  const target = event.target as HTMLInputElement
  emit('update:searchQuery', target.value)
}

const onSubmit = () => {
  emit('search')
}
</script>

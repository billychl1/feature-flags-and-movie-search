<!--
  SearchStates.vue
  Consolidates UI for transient search states (loading, error, empty results)
  So the root stays uncluttered. Keeps logic declarative via simple props.
-->
<template>
  <div>
    <!-- Loading State -->
    <div v-if="loading" class="loading">
      🔍 Searching for movies...
    </div>

    <!-- Error State -->
    <div v-if="error" class="error">
      ❌ {{ error }}
    </div>

    <!-- No Results -->
    <div v-if="searchPerformed && movies.length === 0 && !loading && !error" class="no-results">
      No movies found for "{{ lastSearchQuery }}". Try a different search term.
    </div>
  </div>
</template>

<script setup lang="ts">
import type { Movie } from '../types/types'

interface Props {
  loading: boolean
  error: string | null
  searchPerformed: boolean
  movies: Movie[]
  lastSearchQuery: string
}

defineProps<Props>()
</script>

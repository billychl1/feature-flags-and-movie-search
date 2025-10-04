<!--
  Root application component for Movie Search.
  Orchestrates:
    * Feature flag subscription (dark mode + maintenance)
    * Conditional rendering of search experience vs. maintenance banner
    * Delegation of data states (loading/error/empty) to dedicated SearchStates component
  Intent is to keep branching logic declarative and push actual side-effects into composables.
-->
<template>
  <div :class="themeClass" class="container">
    <div class="header">
      <h1>Movie Search</h1>
    </div>

    <!-- Maintenance Mode Banner -->
    <MaintenanceBanner v-if="flags.maintenance_mode" />

    <!-- Search Section -->
    <SearchForm
      v-else
      :search-query="searchQuery"
      :loading="loading"
      @update:search-query="searchQuery = $event"
      @search="() => searchMovies(flags.maintenance_mode)"
    />

    <!-- Search States (Loading, Error, No Results) -->
    <SearchStates
      v-if="!flags.maintenance_mode"
      :loading="loading"
      :error="error"
      :search-performed="searchPerformed"
      :movies="movies"
      :last-search-query="lastSearchQuery"
    />

    <!-- Movie Results Grid -->
    <MovieGrid
      v-if="!flags.maintenance_mode"
      :movies="movies"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onBeforeUnmount } from 'vue'
import { useFlags } from './composables/useFlags'
import { useMovieSearch } from './composables/useMovieSearch'
import MaintenanceBanner from './components/MaintenanceBanner.vue'
import SearchForm from './components/SearchForm.vue'
import SearchStates from './components/SearchStates.vue'
import MovieGrid from './components/MovieGrid.vue'

// Composables
const { flags, fetchInitialFlags, connectToFlags, disconnectFromFlags } = useFlags()
const {
  searchQuery,
  lastSearchQuery,
  movies,
  loading,
  error,
  searchPerformed,
  searchMovies
} = useMovieSearch()

// Computed properties
const isDarkMode = computed<boolean>(() => flags.value.dark_mode)
const themeClass = computed<string>(() => isDarkMode.value ? 'dark-theme' : 'light-theme')

// Lifecycle hooks
onMounted(() => {
  connectToFlags()
  fetchInitialFlags()
})

onBeforeUnmount(() => {
  disconnectFromFlags()
})
</script>

<style>
/* Add any global styles here */
</style>

<!--
  MovieGrid.vue
  Simple presentational wrapper that renders a responsive-ish grid of MovieCard items.
  Keeps zero internal state so transitions / pagination can be layered on later.
-->
<template>
  <div v-if="movies.length > 0" class="results-grid">
    <MovieCard
      v-for="movie in movies"
      :key="movie.imdbID"
      :movie="movie"
    />
  </div>
</template>

<script setup lang="ts">
import type { Movie } from '../types/types'
import MovieCard from './MovieCard.vue'

interface Props {
  movies: Movie[]
}

defineProps<Props>()
</script>

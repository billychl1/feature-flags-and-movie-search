<!--
  MovieCard.vue
  Renders a single movie result and gracefully handles missing posters.
  Styling kept minimal; alt text uses movie title for accessibility.
-->
<template>
  <div class="movie-card card">
    <img
      v-if="movie.Poster && movie.Poster !== 'N/A'"
      :src="movie.Poster"
      :alt="movie.Title"
      class="movie-poster"
    />
    <div v-else class="movie-poster no-poster">
      No Poster Available
    </div>
    <div class="movie-title">{{ movie.Title }}</div>
    <div class="movie-year">{{ movie.Year }}</div>
  </div>
</template>

<script setup lang="ts">
import type { Movie } from '../types/types'

interface Props {
  movie: Movie
}

defineProps<Props>()
</script>

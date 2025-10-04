// Core search composable; thin wrapper around backend search endpoint.
// Handles maintenance mode check externally (passed in) to keep logic testable.
import { ref } from 'vue'
import type { Movie, MovieSearchResponse } from '../types/types'

export function useMovieSearch() {
  const searchQuery = ref<string>('')
  const lastSearchQuery = ref<string>('')
  const movies = ref<Movie[]>([])
  const loading = ref<boolean>(false)
  const error = ref<string | null>(null)
  const searchPerformed = ref<boolean>(false)

  const searchMovies = async (maintenanceMode: boolean): Promise<void> => {
    if (!searchQuery.value.trim() || maintenanceMode) return

    loading.value = true
    error.value = null
    lastSearchQuery.value = searchQuery.value
    searchPerformed.value = true

    try {
      // Use proxy path instead of direct cross-origin request
      const response = await fetch(`/api/search?title=${encodeURIComponent(searchQuery.value)}`)

      if (!response.ok) {
        if (response.status === 503) {
          error.value = 'Service is currently in maintenance mode. Please try again later.'
        } else {
          error.value = `Search failed: ${response.statusText}`
        }
        movies.value = []
        return
      }

      const data: MovieSearchResponse = await response.json()

      if (data.Search && Array.isArray(data.Search)) {
        movies.value = data.Search
      } else if (data.Error) {
        error.value = data.Error
        movies.value = []
      } else {
        movies.value = []
      }
    } catch (err) {
      error.value = 'Failed to connect to the movie service. Please try again.'
      movies.value = []
      console.error('Search error:', err)
    } finally {
      loading.value = false
    }
  }

  return {
    searchQuery,
    lastSearchQuery,
    movies,
    loading,
    error,
    searchPerformed,
    searchMovies
  }
}

/**
 * Entry point for the Feature Flags admin UI.
 * Keeps boot logic intentionally minimal so the rest of the codebase (components & composables)
 * stays easy to reason about. We just:
 *  1. Import global styles (kept tiny on purpose)
 *  2. Mount the root App component
 * If we later introduce global plugins (router, pinia, analytics) they would be wired here.
 */
import { createApp } from 'vue'
import App from './App.vue'
import './assets/style.css'

createApp(App).mount('#app')

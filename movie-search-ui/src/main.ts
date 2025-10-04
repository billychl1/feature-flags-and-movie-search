/**
 * Entry point for the Movie Search UI.
 * Only mounts the root component + global styles to keep startup deterministic.
 * Future cross-cutting concerns (router, store, telemetry) would be initialized here.
 */
import { createApp } from 'vue'
import './assets/style.css'
import App from './App.vue'

createApp(App).mount('#app')

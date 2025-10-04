<!--
  MaintenanceBanner.vue
  Shown when a maintenance_mode feature flag disables interactive search.
  Kept isolated so we can later expand with countdown / status link without
  touching the rest of the UI tree.
-->
<template>
  <div class="maintenance-mode">
    <h2>🚧 Maintenance Mode</h2>
    <p>The movie search service is currently under maintenance. Please try again later.</p>
  </div>
</template>

<script setup lang="ts">
// Presentational only
</script>

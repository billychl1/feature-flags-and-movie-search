<!--
  Root shell for the Feature Flags admin UI.
  Responsibilities kept intentionally lean:
    * Provide a simple page frame / title.
    * Render the FlagList which owns all CRUD + editing interactions.
  Anything stateful (loading flags, mutations) lives in composables so we could
  swap this shell or embed the list elsewhere without refactoring.
-->
<template>
  <div>
    <h1>Feature Flags UI</h1>
    <FlagList />
  </div>
</template>

<script setup lang="ts">
import FlagList from './components/FlagList.vue'
</script>
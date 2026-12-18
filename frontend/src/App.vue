<template>
  <div class="app-root">
    <div class="aurora-bg">
      <div class="aurora-blob blob-a"></div>
      <div class="aurora-blob blob-b"></div>
      <div class="aurora-blob blob-c"></div>
      <div class="aurora-grid"></div>
    </div>
    <router-view v-slot="{ Component }">
      <transition name="page" mode="out-in">
        <component :is="Component" />
      </transition>
    </router-view>
  </div>
</template>

<script setup>
</script>

<style scoped>
.app-root {
  height: 100%;
  position: relative;
}
</style>

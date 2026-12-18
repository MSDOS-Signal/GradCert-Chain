<template>
  <div class="home-redirect">
    <div class="glass card-pad loading-card">
      <div class="spinner"></div>
      <div class="muted">正在为你跳转到工作台…</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { roleHome } from '@/router'

const auth = useAuthStore()
const router = useRouter()

onMounted(() => {
  router.replace(roleHome(auth.role))
})
</script>

<style scoped>
.home-redirect {
  display: grid;
  place-items: center;
  height: 60vh;
}

.loading-card {
  display: grid;
  justify-items: center;
  gap: 14px;
  padding: 34px 46px;
}

.spinner {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: 3px solid rgba(10, 132, 255, 0.18);
  border-top-color: #0a84ff;
  animation: spin 0.9s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>

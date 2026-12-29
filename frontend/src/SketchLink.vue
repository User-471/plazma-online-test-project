<script setup lang="ts">
// В чистой копии проекта локальный HTML может отсутствовать.
const [sketchUrl] = Object.values(import.meta.glob<string>('../../dev_docs/order-sketch.html', {
  eager: true,
  query: '?url',
  import: 'default',
}))
</script>

<template>
  <a
    v-if="sketchUrl"
    :href="sketchUrl"
    target="_blank"
    rel="noopener"
    aria-label="Открыть эскиз в новой вкладке"
  >
    Открыть эскиз
    <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor"
         stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
      <path d="M14 4h6v6M20 4 10 14M10 5H5a1 1 0 0 0-1 1v13a1 1 0 0 0 1 1h13a1 1 0 0 0 1-1v-5" />
    </svg>
  </a>
</template>

<style scoped>
a {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  margin-left: auto;
  min-height: 44px;
  padding: 0 14px;
  color: #5034cb;
  background: white;
  border: 1px solid #d6cffb;
  border-radius: 12px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: normal;
  text-decoration: none;
}

a:hover { background: #eeebff; }
a:focus-visible { outline: 3px solid #a69aff; outline-offset: 4px; }
</style>

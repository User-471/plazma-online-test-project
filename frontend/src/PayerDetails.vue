<script setup lang="ts">
import type { Order } from './order'

defineProps<{ payer: Order['payer'] }>()
</script>

<template>
  <details class="payer panel">
    <summary>
      <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor"
           stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M3 21h18M5 21V4a1 1 0 0 1 1-1h9a1 1 0 0 1 1 1v17m0-12h3a1 1 0 0 1 1 1v11M9 7h3m-3 4h3m-3 4h3" />
      </svg>
      <span><small>Плательщик</small>{{ payer.name }}</span>
      <span class="action">Реквизиты</span>
      <svg class="chevron" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor"
           stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="m6 9 6 6 6-6" />
      </svg>
    </summary>
    <dl>
      <div><dt>ИНН</dt><dd>{{ payer.inn }}</dd></div>
      <div><dt>КПП</dt><dd>{{ payer.kpp }}</dd></div>
      <div><dt>Адрес</dt><dd>{{ payer.address }}</dd></div>
      <div><dt>Электронная почта</dt><dd><a :href="'mailto:' + payer.email">{{ payer.email }}</a></dd></div>
    </dl>
    <p>{{ payer.note }}</p>
  </details>
</template>

<script setup>
import { useId } from 'vue'

defineProps({ rotulo: String, ajuda: String, erro: String })
const id = useId()
</script>

<template>
  <div class="campo">
    <label :for="id">{{ rotulo }}</label>
    <slot :id="id" />
    <p v-if="ajuda && !erro" class="ajuda">{{ ajuda }}</p>
    <p v-if="erro" class="erro-campo" role="alert">{{ erro }}</p>
  </div>
</template>

<script setup>
import { ref, watch, nextTick, onBeforeUnmount } from 'vue'

const props = defineProps({ aberta: Boolean, titulo: String, largura: { type: String, default: '' } })
const emit = defineEmits(['fechar'])
const el = ref(null)

watch(() => props.aberta, async (v) => {
  await nextTick()
  if (!el.value) return
  if (v && !el.value.open) el.value.showModal()
  if (!v && el.value.open) el.value.close()
}, { immediate: true })

onBeforeUnmount(() => { if (el.value?.open) el.value.close() })
</script>

<template>
  <dialog ref="el" class="janela" :aria-label="titulo" @cancel.prevent="emit('fechar')" @click.self="emit('fechar')">
    <div v-if="aberta" class="m-3 rounded-3xl bg-papel p-6 shadow-xl" :class="largura">
      <h2 v-if="titulo" class="mb-3 text-2xl text-argila">{{ titulo }}</h2>
      <slot />
    </div>
  </dialog>
</template>

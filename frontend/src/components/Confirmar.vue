<script setup>
import Janela from './Janela.vue'

defineProps({
  aberta: Boolean, titulo: String, texto: String,
  confirmar: { type: String, default: 'Confirmar' }, perigo: { type: Boolean, default: true },
})
const emit = defineEmits(['confirmar', 'fechar'])
</script>

<template>
  <Janela :aberta="aberta" :titulo="titulo" @fechar="emit('fechar')">
    <p class="mb-6 text-secundario">{{ texto }}</p>
    <div class="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
      <button type="button" class="btn btn-sutil" @click="emit('fechar')">Voltar</button>
      <button type="button" class="btn" :class="perigo ? 'btn-perigo' : 'btn-primario'" @click="emit('confirmar')">{{ confirmar }}</button>
    </div>
  </Janela>
</template>

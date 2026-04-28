<script setup>
import { computed, onMounted, reactive, ref } from 'vue'

defineProps({
  popup: {
    type: Object,
    required: true
  },
  currentIndex: {
    type: Number,
    default: 0
  },
  totalCount: {
    type: Number,
    default: 1
  }
})

defineEmits(['close', 'previous'])

const position = reactive({ x: 0, y: 0 })
const dragStart = reactive({ x: 0, y: 0, pointerX: 0, pointerY: 0 })
const dragging = ref(false)
const hideToday = ref(false)

const windowStyle = computed(() => ({
  transform: `translate(${position.x}px, ${position.y}px)`
}))

function clampPosition(x, y) {
  const maxX = Math.max(12, window.innerWidth - 380)
  const maxY = Math.max(12, window.innerHeight - 220)

  return {
    x: Math.min(Math.max(12, x), maxX),
    y: Math.min(Math.max(12, y), maxY)
  }
}

function startDrag(event) {
  dragging.value = true
  dragStart.x = position.x
  dragStart.y = position.y
  dragStart.pointerX = event.clientX
  dragStart.pointerY = event.clientY
  event.currentTarget.setPointerCapture(event.pointerId)
}

function drag(event) {
  if (!dragging.value) return

  const next = clampPosition(
    dragStart.x + event.clientX - dragStart.pointerX,
    dragStart.y + event.clientY - dragStart.pointerY
  )

  position.x = next.x
  position.y = next.y
}

function stopDrag() {
  dragging.value = false
}

onMounted(() => {
  position.x = Math.max(12, window.innerWidth - 460)
  position.y = 96
})
</script>

<template>
  <div class="popup-window-layer">
    <section class="popup-window" :style="windowStyle" role="dialog" aria-modal="false" aria-labelledby="popup-title">
      <div
        class="popup-window-title"
        @pointerdown="startDrag"
        @pointermove="drag"
        @pointerup="stopDrag"
        @pointercancel="stopDrag"
      >
        <span v-if="totalCount > 1">{{ currentIndex + 1 }} / {{ totalCount }}</span>
        <span v-else>팝업</span>
      </div>
      <h2 id="popup-title">{{ popup.title }}</h2>
      <p class="popup-content">{{ popup.content }}</p>
      <div class="popup-actions">
        <label class="popup-hide-today">
          <input v-model="hideToday" type="checkbox" />
          <span>오늘은 다시 보지 않기</span>
        </label>
        <div class="popup-navigation">
          <button
            v-if="totalCount > 1"
            class="secondary"
            type="button"
            :disabled="currentIndex === 0"
            @click="$emit('previous', { hideToday })"
          >
            이전
          </button>
          <button type="button" @click="$emit('close', { hideToday })">
            {{ currentIndex + 1 < totalCount ? '다음' : '닫기' }}
          </button>
        </div>
      </div>
    </section>
  </div>
</template>

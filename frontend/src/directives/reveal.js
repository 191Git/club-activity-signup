const prefersReducedMotion = () =>
  typeof window !== 'undefined' &&
  window.matchMedia &&
  window.matchMedia('(prefers-reduced-motion: reduce)').matches

/**
 * v-reveal：元素首次进入视口时加上 is-revealed，触发 bounceInUp 入场动画。
 * 只触发一次；卸载时断开 IntersectionObserver；尊重 prefers-reduced-motion。
 */
export default {
  mounted(el, binding) {
    el.classList.add('reveal')
    const delay = typeof binding.value === 'number' ? binding.value : 0
    if (delay > 0) {
      el.style.animationDelay = delay + 'ms'
    }
    if (!('IntersectionObserver' in window) || prefersReducedMotion()) {
      el.classList.add('is-revealed')
      return
    }
    const observer = new IntersectionObserver(
      (entries, obs) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            el.classList.add('is-revealed')
            obs.unobserve(el)
          }
        })
      },
      { threshold: 0.12, rootMargin: '0px 0px -8% 0px' }
    )
    el.__revealObserver = observer
    observer.observe(el)
  },
  unmounted(el) {
    if (el.__revealObserver) {
      el.__revealObserver.disconnect()
      delete el.__revealObserver
    }
  }
}

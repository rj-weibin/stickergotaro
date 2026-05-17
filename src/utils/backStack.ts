// Global back-button handler stack for Android back gesture / hardware back button.
// Components push a close-handler when a modal opens; the Capacitor backButton event
// pops the top handler and calls it, preventing the default "exit app" behaviour.
type Handler = () => void

const handlers: Handler[] = []

export const backStack = {
  /** Register a handler. Returns a cleanup function that removes it from the stack. */
  push(fn: Handler): () => void {
    handlers.push(fn)
    return () => {
      const i = handlers.lastIndexOf(fn)
      if (i >= 0) handlers.splice(i, 1)
    }
  },
  /** Call the topmost handler (if any). Returns true if something was handled. */
  handleBack(): boolean {
    if (handlers.length === 0) return false
    const fn = handlers.pop()!
    fn()
    return true
  }
}

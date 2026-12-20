// Small registry so the Android hardware Back button closes open modals/drawers first.
const handlers = [];

export function registerBackHandler(handler) {
  if (typeof handler !== 'function') return () => {};
  handlers.push(handler);
  return () => {
    const index = handlers.indexOf(handler);
    if (index >= 0) handlers.splice(index, 1);
  };
}

/** Runs the newest open-modal handler first. Returns true when the Back press was consumed. */
export function runBackHandlers() {
  for (let i = handlers.length - 1; i >= 0; i -= 1) {
    try {
      if (handlers[i]()) return true;
    } catch { /* keep trying other handlers */ }
  }
  return false;
}

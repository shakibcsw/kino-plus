/**
 * Lightweight structured logger modeled after Android's Log / Logger (d, i, w, e).
 */
export const logger = {
  d(tag: string, message: string, ...args: unknown[]) {
    if (typeof __DEV__ === 'undefined' || __DEV__) {
      console.debug(`[${tag}] ${message}`, ...args);
    }
  },
  i(tag: string, message: string, ...args: unknown[]) {
    console.info(`[${tag}] ${message}`, ...args);
  },
  w(tag: string, message: string, ...args: unknown[]) {
    console.warn(`[${tag}] ${message}`, ...args);
  },
  e(tag: string, message: string, ...args: unknown[]) {
    console.error(`[${tag}] ${message}`, ...args);
  },
};

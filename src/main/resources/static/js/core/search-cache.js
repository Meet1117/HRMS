/**
 * search-cache.js – remembers search results so typing doesn't ask the server again and again
 * (used by autocomplete.js; no DOM, so it can be tested on its own).
 *
 *  - LRU: a Map keeps insertion order; a hit is moved to the end and the oldest entry is dropped when
 *    the cache is full – O(1) per operation.
 *  - Prefix narrowing: matching is "contains", so the results for "meet" are a subset of those for
 *    "mee". When a shorter text's result was complete (the server returned fewer than its limit), the
 *    longer text is answered by filtering that result locally – O(k) – instead of a request.
 */
export class LruCache {
  constructor(capacity) {
    this.capacity = capacity;
    this.map = new Map();
  }

  get(key) {
    if (!this.map.has(key)) return undefined;
    const value = this.map.get(key);
    this.map.delete(key);                 // re-insert → most recently used
    this.map.set(key, value);
    return value;
  }

  set(key, value) {
    this.map.delete(key);
    this.map.set(key, value);
    if (this.map.size > this.capacity) this.map.delete(this.map.keys().next().value);   // oldest
  }

  get size() {
    return this.map.size;
  }
}

/**
 * @param matches (item, text) => boolean – the server's rule
 * @param rank    (item, text) => number  – the server's order (lower = better)
 */
export function createSearchCache({ capacity = 50, minChars = 3, matches, rank }) {
  const cache = new LruCache(capacity);
  return {
    /** The items for `text` without a request, or null. */
    lookup(text) {
      const hit = cache.get(text);
      if (hit) return hit.items;
      for (let length = text.length - 1; length >= minChars; length -= 1) {
        const shorter = cache.get(text.slice(0, length));
        if (shorter?.complete) {
          const narrowed = shorter.items.filter((item) => matches(item, text))
            .sort((a, b) => rank(a, text) - rank(b, text));
          cache.set(text, { items: narrowed, complete: true });
          return narrowed;
        }
      }
      return null;
    },
    /** @param complete true when the server returned everything (fewer items than its limit) */
    store(text, items, complete) {
      cache.set(text, { items, complete });
    },
  };
}

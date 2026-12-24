import posts from "./posts.json"

/** Newest first. */
export const ARTICLES = [...posts].sort((a, b) => b.published.localeCompare(a.published))

export const AUTHOR = "dr Nenad Zarić"

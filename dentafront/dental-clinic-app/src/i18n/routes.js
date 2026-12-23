/** Every page a visitor can open in both languages. English lives under /en; staff pages are Serbian only. */
export const ROUTES = {
  home: { sr: "/", en: "/en" },
  services: { sr: "/usluge", en: "/en/services" },
  area: { sr: "/usluge/:slug", en: "/en/services/:slug" },
  about: { sr: "/o-ordinaciji", en: "/en/about" },
  gallery: { sr: "/galerija", en: "/en/gallery" },
  blog: { sr: "/blog", en: "/en/blog" },
  post: { sr: "/blog/:slug", en: "/en/blog/:slug" },
  contact: { sr: "/kontakt", en: "/en/contact" },
  privacy: { sr: "/politika-privatnosti", en: "/en/privacy-policy" },
  login: { sr: "/login", en: "/en/login" },
  register: { sr: "/register", en: "/en/register" },
  verifyPhone: { sr: "/verify-phone", en: "/en/verify-phone" },
  forgotPassword: { sr: "/forgot-password", en: "/en/forgot-password" },
  resetPassword: { sr: "/reset-password", en: "/en/reset-password" },
  appointments: { sr: "/patient/dashboard", en: "/en/patient/dashboard" },
  book: { sr: "/patient/book", en: "/en/patient/book" },
}

/** The main menu, in this order. */
export const NAV_ROUTES = ["services", "about", "blog", "contact"]

/** Addresses of the previous version of the site, kept so that old links and bookmarks still work. */
export const REDIRECTS = {
  "/services": "/usluge",
  "/services/*": "/usluge",
  "/team": "/o-ordinaciji",
  "/nurses": "/o-ordinaciji",
  "/nurse/:id": "/o-ordinaciji",
  "/profile/:slug": "/o-ordinaciji",
  "/doctor/:id": "/o-ordinaciji",
  "/contact": "/kontakt",
}

export function languageOf(pathname) {
  return pathname === "/en" || pathname.startsWith("/en/") ? "en" : "sr"
}

export function pathTo(lang, route, slug) {
  const pattern = ROUTES[route][lang]
  return slug ? pattern.replace(":slug", slug) : pattern
}

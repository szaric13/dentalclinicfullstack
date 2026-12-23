# 9. Frontend in the design of the clinic's site, without a UI library

**Status:** accepted

**Context.** The clinic has a site, [drzaric.rs](https://drzaric.rs), with its own design and texts in two languages. The
first frontend of this application looked different, repeated the same code on many pages and could not be used well
with a keyboard.

**Decision.**

- The pages are rebuilt in the design of the clinic's site. Colours, type and spacing are variables in
  [`tokens.css`](../../dentafront/dental-clinic-app/src/styles/tokens.css); every component has its own CSS Module.
- The address decides the language: `/usluge` and `/en/services`. [`routes.js`](../../dentafront/dental-clinic-app/src/i18n/routes.js)
  lists both, so every page can be shared and indexed. The panel of the practice is Serbian only.
- The tooth is a formula ([`shape.js`](../../dentafront/dental-clinic-app/src/tooth/shape.js)) turned into triangles in a
  worker and drawn with plain WebGL, about 10 kB in all. A picture stands in for it until then and where WebGL is missing.
- Dialogs, radio buttons and fold-out questions are the browser's own, which brings keyboard support without a library.
- Public pages name drzaric.rs as their canonical address (`VITE_SITE_URL`), so that a copy does not compete with it in
  search results.

**Alternatives.** Tailwind CSS was used before; layered gradients and scroll-driven sizes would mostly have been escapes
from it. three.js would have drawn the tooth with less code of our own, but weighs more than the rest of the site.

**Consequences.** New screens are built from `src/components`. Changing what the application stores about people also
means changing [`privacy.js`](../../dentafront/dental-clinic-app/src/content/privacy.js), which describes it.

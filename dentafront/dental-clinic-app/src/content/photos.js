const files = import.meta.glob("../assets/photos/*.webp", { eager: true, query: "?url", import: "default" })

/** All widths of a photo that exist, for srcset. File names are <name>-<nominal width>.webp. */
function photo(name, width, height, widths) {
  const url = (w) => files[`../assets/photos/${name}-${w}.webp`]
  return {
    width,
    height,
    src: url(widths[Math.min(1, widths.length - 1)]),
    srcSet: widths.map((w) => `${url(w)} ${Math.min(w, width)}w`).join(", "),
  }
}

export const PORTRAITS = {
  nenad: photo("nenad", 768, 768, [480, 768]),
  tanja: photo("tanja", 768, 768, [480, 768]),
}

export const MAP = photo("map", 1600, 1000, [800, 1600])

export const GALLERY = [
  {
    ...photo("room-wide", 2200, 1238, [640, 1280, 2200]),
    sr: "Ordinacija u celini: stomatološka stolica, radna jedinica, lampa i ekran sa NZ znakom",
    en: "The whole treatment room: dental chair, dental unit, lamp and a screen showing the NZ mark",
  },
  {
    ...photo("room-door", 1152, 2048, [640, 1280]),
    sr: "Pogled kroz vrata na stomatološku stolicu i ekran sa NZ znakom",
    en: "A view through the door of the dental chair and a screen showing the NZ mark",
  },
  {
    ...photo("waiting-door", 1152, 2048, [640, 1280]),
    sr: "Čekaonica viđena kroz otvorena vrata: fotelje, okrugli stočić i orhideja pored prozora",
    en: "The waiting room seen through an open door: armchairs, a round table and an orchid by the window",
  },
  {
    ...photo("niches", 900, 1600, [640, 1280]),
    sr: "Tri osvetljene niše u zidu čekaonice sa biljkama, figurom slona i malim radiom",
    en: "Three lit niches in the waiting room wall with plants, an elephant figurine and a small radio",
  },
  {
    ...photo("chair-screen", 1152, 2048, [640, 1280]),
    sr: "Stomatološka stolica i lampa, sa ekranom na kom je NZ znak",
    en: "The dental chair and lamp, with a screen showing the NZ mark",
  },
  {
    ...photo("chair-counter", 1152, 2048, [640, 1280]),
    sr: "Stomatološka stolica ispred radnog pulta i ormarića u boji peska",
    en: "The dental chair in front of a sand-coloured work counter and cabinets",
  },
  {
    ...photo("waiting-niches", 1152, 2048, [640, 1280]),
    sr: "Fotelje i niše sa toplim svetlom u uglu čekaonice",
    en: "Armchairs and warmly lit niches in a corner of the waiting room",
  },
  {
    ...photo("screen", 900, 1600, [640, 1280]),
    sr: "Izbliza: ekran sa NZ znakom i stomatološka lampa",
    en: "Close-up: a screen showing the NZ mark and the dental lamp",
  },
]

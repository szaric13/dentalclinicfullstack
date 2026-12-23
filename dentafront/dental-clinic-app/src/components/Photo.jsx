/** @param photo from content/photos.js; @param sizes how wide it is shown, so that the browser picks a file */
export default function Photo({ photo, sizes, alt, eager, ...rest }) {
  return (
    <img
      src={photo.src}
      srcSet={photo.srcSet}
      sizes={sizes}
      width={photo.width}
      height={photo.height}
      alt={alt}
      loading={eager ? "eager" : "lazy"}
      decoding="async"
      {...rest}
    />
  )
}

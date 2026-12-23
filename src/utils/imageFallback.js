export const DEFAULT_FALLBACK_IMAGE = '/image-unavailable.svg';

export function showUnavailableImage({ currentTarget }) {
  if (currentTarget.getAttribute('src') !== DEFAULT_FALLBACK_IMAGE) {
    currentTarget.setAttribute('src', DEFAULT_FALLBACK_IMAGE);
  }
}

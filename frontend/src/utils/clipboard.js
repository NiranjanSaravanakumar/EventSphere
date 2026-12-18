/**
 * Copy text to the system clipboard with a fallback textarea path for
 * non-secure contexts, invoking onSuccess when the copy succeeds.
 */
export const copyToClipboard = (text, onSuccess) => {
  if (!text) return;
  if (navigator.clipboard && window.isSecureContext) {
    navigator.clipboard.writeText(text).then(() => onSuccess?.()).catch(console.error);
    return;
  }
  const ta = Object.assign(document.createElement('textarea'), {
    value: text,
    style: 'position:fixed;left:-9999px',
  });
  document.body.appendChild(ta);
  ta.select();
  try {
    document.execCommand('copy');
    onSuccess?.();
  } catch {
    // Clipboard unavailable
  }
  document.body.removeChild(ta);
};

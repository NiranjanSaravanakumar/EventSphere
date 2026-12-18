/**
 * Format an ISO LocalDateTime string for display, omitting the clock time
 * when it is midnight (00:00), which represents an optional/unset event time.
 */
export const formatEventDate = (iso, fallback = '—') => {
  if (!iso) return fallback;
  const dt = new Date(iso);
  const hasTime = dt.getHours() !== 0 || dt.getMinutes() !== 0;
  return dt.toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    ...(hasTime ? { hour: '2-digit', minute: '2-digit' } : {}),
  });
};


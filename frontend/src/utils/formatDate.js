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

/**
 * Format a short registration close date, omitting sentinel 23:59 when close time was omitted.
 */
export const formatShortCloseDate = (iso) => {
  if (!iso) return '';
  const dt = new Date(iso);
  const isEndOfDaySentinel = dt.getHours() === 23 && dt.getMinutes() === 59;
  return dt.toLocaleDateString('en-US', {
    month: 'short',
    day: 'numeric',
    ...(isEndOfDaySentinel ? {} : { hour: '2-digit', minute: '2-digit' }),
  });
};

/**
 * Return today's local calendar date as YYYY-MM-DD for HTML date input min bounds.
 */
export const getLocalTodayString = () => {
  const d = new Date();
  const yyyy = d.getFullYear();
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const dd = String(d.getDate()).padStart(2, '0');
  return `${yyyy}-${mm}-${dd}`;
};


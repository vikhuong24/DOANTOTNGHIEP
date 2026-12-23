// HTML date inputs use a calendar day, not a UTC timestamp.
export function inputDate(offset = 0, date = new Date()) {
  const day = new Date(date);
  day.setDate(day.getDate() + offset);
  return [day.getFullYear(), String(day.getMonth() + 1).padStart(2, '0'), String(day.getDate()).padStart(2, '0')].join('-');
}

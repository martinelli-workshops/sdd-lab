// Workshop variant: 1.5 days is the default, ?days=1 selects the one-day workshop.
//   data-only="day" | "full"   element exists only in the one-day or only in the 1.5-day variant
//   data-day="text"            replaces the text in the one-day variant
//   data-minutes-day="25"      replaces the minutes of a timer in the one-day variant
//   a[data-deck]               link that keeps the selected variant
// Runs before deck.js, so Reveal and the timers only see the slides of the selected variant.
(function () {
  var oneDay = new URLSearchParams(location.search).get('days') === '1';
  document.documentElement.setAttribute('data-variant', oneDay ? 'day' : 'full');
  document.querySelectorAll('[data-only="' + (oneDay ? 'full' : 'day') + '"]').forEach(function (e) { e.remove(); });
  if (!oneDay) return;
  document.querySelectorAll('[data-day]').forEach(function (e) { e.textContent = e.getAttribute('data-day'); });
  document.querySelectorAll('[data-minutes-day]').forEach(function (e) { e.setAttribute('data-minutes', e.getAttribute('data-minutes-day')); });
  document.querySelectorAll('a[data-deck]').forEach(function (a) { a.setAttribute('href', a.getAttribute('href') + '?days=1'); });
})();

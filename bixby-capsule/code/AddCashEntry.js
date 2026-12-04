// Runs on Bixby's serverless JS runtime (js-runtime-version 2).
// No http calls: it only builds the deep link for the Android app.
const URI_PREFIX = 'cashbook://add?text=';

export default function AddCashEntry({ entryText }) {
  const text = String(entryText || '').trim();
  if (!text) {
    throw new Error('AddCashEntry: entryText is empty');
  }
  return {
    text: text,
    uri: URI_PREFIX + encodeURIComponent(text),
  };
}

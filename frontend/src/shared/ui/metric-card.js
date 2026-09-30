import { escapeHtml } from '../lib/formatters.js';
import { icon } from './icons.js';
export function metricCard(title, value, caption, ico, options = {}) {
  const attrs = options.action ? ` data-action="${escapeHtml(options.action)}"${options.detail ? ` data-detail="${escapeHtml(options.detail)}"` : ""}` : "";
  return `<article class="metric-card${options.action ? " metric-card-clickable" : ""}"${attrs}><span class="metric-icon">${icon(ico, 18)}</span><div><strong>${escapeHtml(value)}</strong><span>${escapeHtml(title)}</span><small>${escapeHtml(caption)}</small></div></article>`;
}

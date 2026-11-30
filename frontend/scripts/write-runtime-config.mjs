import { writeFileSync } from 'node:fs';

const apiHost = process.env.API_HOST;
if (!apiHost) throw new Error('API_HOST must contain the deployed backend hostname.');

const apiUrl = `${apiHost.startsWith('http') ? apiHost : `https://${apiHost}`}/api`;
writeFileSync('dist/club-booking/browser/runtime-config.js',
  `window.__APP_CONFIG__ = { apiUrl: ${JSON.stringify(apiUrl)} };\n`);

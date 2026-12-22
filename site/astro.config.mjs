import { defineConfig } from 'astro/config';
// The domain is the one named in docs/PLAN_site_growth.md. Change SITE_URL for the staging domain.
export default defineConfig({
  site: process.env.SITE_URL || 'https://shreemathibaliga.com',
  output: 'static',
  trailingSlash: 'always',
  build: { format: 'directory' },
  devToolbar: { enabled: false },
});

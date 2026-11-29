import { defineConfig } from 'vitepress';

export default defineConfig({
  title: 'ShopStack',
  description: 'Documentation for ShopStack: an interview-prep e-commerce backend built in four phases on Spring Boot 4 / Java 25.',
  base: '/shopstack/',
  cleanUrls: true,
  lastUpdated: false,
  ignoreDeadLinks: [/^(\.\/)?\.\.\//, /^https?:\/\/localhost/, /\/postman\//],
  appearance: true,
  head: [['link', { rel: 'icon', type: 'image/svg+xml', href: '/shopstack/logo.svg' }]],
  themeConfig: {
    logo: '/logo.svg',
    siteTitle: 'ShopStack',
    nav: [
      { text: 'Guide', link: '/run' },
      { text: 'Architecture', link: '/architecture' },
      { text: 'API', link: '/api' },
      { text: 'Testing', link: '/testing' },
    ],
    sidebar: [
      {
        text: 'Introduction',
        items: [
          { text: 'Overview', link: '/' },
          { text: 'Architecture', link: '/architecture' },
          { text: 'Roadmap', link: '/roadmap' },
        ],
      },
      {
        text: 'Run it',
        items: [
          { text: 'Guide', link: '/run' },
          { text: 'Testing: Swagger, Postman, curl, k6', link: '/testing' },
          { text: 'JVM tuning notes', link: '/jvm-tuning' },
        ],
      },
      {
        text: 'Phases',
        items: [
          { text: 'Messaging: outbox, idempotency, saga', link: '/messaging' },
          { text: 'Caching & resilience', link: '/resilience' },
          { text: 'Security: JWT auth', link: '/security' },
          { text: 'Scaling: multi-instance behind nginx', link: '/scaling' },
        ],
      },
      {
        text: 'Reference',
        items: [
          { text: 'API reference', link: '/api' },
          { text: 'Decisions', link: '/decisions' },
          { text: 'Demo: indexing and the N+1 problem', link: '/demos/indexing-and-n-plus-one' },
        ],
      },
    ],
    socialLinks: [{ icon: 'github', link: 'https://github.com/nandan-thakur/shopstack' }],
    search: { provider: 'local' },
    outline: { level: [2, 3], label: 'On this page' },
    footer: { message: 'ShopStack documentation', copyright: 'Interview-prep project' },
    editLink: {
      pattern: 'https://github.com/nandan-thakur/shopstack/edit/main/docs/:path',
      text: 'Edit this page on GitHub',
    },
  },
});

export default {
  experimental: { cpus: 1 },
  transpilePackages: [
    "@omnilens/ai-runtime",
    "@omnilens/framed-engine",
    "@omnilens/futuristic-lab",
    "@omnilens/design-engine",
    "@omnilens/recipe-schema",
  ],
  devIndicators: false,
} satisfies import("next").NextConfig;

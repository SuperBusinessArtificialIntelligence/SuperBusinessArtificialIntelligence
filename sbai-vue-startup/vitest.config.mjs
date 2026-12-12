import { defineConfig } from 'vitest/config';
import vue from '@vitejs/plugin-vue';
import { fileURLToPath, URL } from 'node:url';

export default defineConfig({
    plugins: [vue()],
    resolve: {
        alias: {
            '@': fileURLToPath(new URL('./src', import.meta.url))
        }
    },
    test: {
        environment: 'jsdom',
        include: ['src/**/*.{test,spec}.{js,mjs}', 'cli/**/*.{test,spec}.{js,mjs}'],
        clearMocks: true,
        restoreMocks: true,
        testTimeout: 20000,
        hookTimeout: 20000
    }
});

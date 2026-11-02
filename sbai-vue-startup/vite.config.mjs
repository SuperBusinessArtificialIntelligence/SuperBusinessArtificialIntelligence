import { fileURLToPath, URL } from 'node:url';

import { PrimeVueResolver } from '@primevue/auto-import-resolver';
import vue from '@vitejs/plugin-vue';
import Components from 'unplugin-vue-components/vite';
import { defineConfig } from 'vite';

// https://vitejs.dev/config/
export default defineConfig({
    optimizeDeps: {
        noDiscovery: true,
        include: ['quill']
    },
    plugins: [
        vue(),
        Components({
            resolvers: [PrimeVueResolver()]
        })
    ],
    resolve: {
        alias: {
            '@': fileURLToPath(new URL('./src', import.meta.url))
        }
    },
    build: {
        rollupOptions: {
            output: {
                manualChunks: {
                    primevue: [
                        'primevue/button',
                        'primevue/datatable',
                        'primevue/chart',
                        'primevue/dialog',
                        'primevue/card',
                        'primevue/avatar',
                        'primevue/chip',
                        'primevue/badge',
                        'primevue/skeleton',
                        'primevue/panel',
                        'primevue/textarea',
                        'primevue/selectbutton',
                        'primevue/column',
                        'primevue/scrollpanel',
                        'primevue/toast',
                        'primevue/confirmdialog'
                    ],
                    echarts: ['echarts', 'vue-echarts'],
                    vendor: ['vue', 'vue-router', 'pinia'],
                    quill: ['quill']
                }
            }
        },
        minify: 'terser',
        terserOptions: {
            compress: {
                drop_console: true,
                drop_debugger: true,
                passes: 3,
                toplevel: true
            },
            mangle: {
                toplevel: true,
                properties: false
            },
            format: {
                comments: false,
                ecma: 2020
            }
        }
    },
    server: {
        proxy: {
            '/api': {
                target: process.env.VITE_BACKEND_URL || 'http://localhost:8080',
                changeOrigin: true
            },
            '/ws': {
                target: process.env.VITE_BACKEND_URL || 'http://localhost:8080',
                changeOrigin: true,
                ws: true
            }
        }
    }
});

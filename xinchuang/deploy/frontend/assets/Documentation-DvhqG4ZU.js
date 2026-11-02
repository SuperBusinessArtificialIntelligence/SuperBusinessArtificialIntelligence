import{_ as t}from"./index-BTErLO6G.js";import{f as s,a4 as d,h as e,o as i}from"./vendor-BH-MJspk.js";import"./primevue-BAwVUczX.js";const o={},n={class:"card"};function l(r,a){return i(),s("div",n,a[0]||(a[0]=[d(`<div class="font-semibold text-2xl mb-4" data-v-dd66dad9>Documentation</div><div class="font-semibold text-xl mb-4" data-v-dd66dad9>Get Started</div><p class="text-lg mb-4" data-v-dd66dad9> Atlantis is an application template and is based on <a href="https://github.com/vuejs/create-vue" class="font-medium text-primary hover:underline" data-v-dd66dad9>create-vue</a>, the recommended way to start a Vite-powered Vue projects. </p><p class="text-lg mb-4" data-v-dd66dad9>To get started, extract the contents of the zip file, cd to the directory and install the dependencies with npm, yarn or pnpm.</p><pre class="app-code" data-v-dd66dad9><code data-v-dd66dad9>npm install
npm run dev</code></pre><p class="text-lg mb-4" data-v-dd66dad9>Navigate to <i class="bg-highlight px-2 py-1 rounded-border not-italic text-base" data-v-dd66dad9>http://localhost:5173/</i> to view the application in your local environment.</p><div class="font-semibold text-xl mb-4" data-v-dd66dad9>Structure</div><p class="text-lg mb-4" data-v-dd66dad9>Atlantis consists of a couple folders, demos and layout have been separated so that you can easily remove what is not necessary for your application like the demos.</p><ul class="leading-normal list-disc pl-8 text-lg mb-4" data-v-dd66dad9><li data-v-dd66dad9><span class="text-primary font-medium" data-v-dd66dad9>src/layout</span>: Main layout files, needs to be present.</li><li data-v-dd66dad9><span class="text-primary font-medium" data-v-dd66dad9>src/views</span>: Demo pages like Dashboard.</li><li data-v-dd66dad9><span class="text-primary font-medium" data-v-dd66dad9>public/demo</span>: Publicly accessible assets used in demos</li><li data-v-dd66dad9><span class="text-primary font-medium" data-v-dd66dad9>public/layout</span>: Publicly accessible assets used in layout</li><li data-v-dd66dad9><span class="text-primary font-medium" data-v-dd66dad9>src/assets/demo</span>: Styles used in demos</li><li data-v-dd66dad9><span class="text-primary font-medium" data-v-dd66dad9>src/assets/layout</span>: Styles of the main layout</li></ul><div class="font-semibold text-xl my-4" data-v-dd66dad9>Layout Composable</div><p class="text-lg mb-4" data-v-dd66dad9> The <span class="bg-highlight px-2 py-1 rounded-border not-italic text-base" data-v-dd66dad9>src/layout/composables/layout.js</span> is a composable that manages the layout state changes including dark mode, PrimeVue theme, menu modes and states. Use this composable to change the initial configuration and handle changes reactively. </p><pre class="app-code" data-v-dd66dad9><code data-v-dd66dad9>&lt;script setup&gt;
import { useLayout } from &#39;@/layout/composables/layout&#39;;

const { layoutConfig } = useLayout();
    layoutConfig.menuMode = &#39;slim&#39;;                            // change to slim mode
    layoutConfig.darkTheme = !layoutConfig.darkTheme;          // change color scheme
&lt;/script&gt;
</code></pre><div class="font-semibold text-xl mb-4" data-v-dd66dad9>Menu</div><p class="text-lg mb-4" data-v-dd66dad9> Main menu is defined at <span class="bg-highlight px-2 py-1 rounded-border not-italic text-base" data-v-dd66dad9>src/layout/AppMenu.vue</span> file. Update the <i class="bg-highlight px-2 py-1 rounded-border not-italic text-base" data-v-dd66dad9>model</i> property to define your own menu items. </p><pre class="app-code" data-v-dd66dad9><code data-v-dd66dad9>const model = ref([
{
    label: &#39;Dashboards&#39;,
    icon: &#39;pi pi-home&#39;,
    items: [
        {
            label: &#39;E-Commerce&#39;,
            icon: &#39;pi pi-fw pi-home&#39;,
            to: &#39;/&#39;
        },
        {
            label: &#39;Banking&#39;,
            icon: &#39;pi pi-fw pi-image&#39;,
            to: &#39;/dashboard-banking&#39;
        }
    ]
},
//...
</code></pre><div class="font-semibold text-xl mb-4" data-v-dd66dad9>Breadcrumb</div><p class="text-lg mb-4" data-v-dd66dad9> Breadcrumb component at the topbar section is dynamic and retrieves the path information from the router using the <span class="text-primary font-medium" data-v-dd66dad9>meta.breadcrumb</span> property. </p><pre class="app-code" data-v-dd66dad9><code data-v-dd66dad9>{
    path: &#39;/uikit/formlayout&#39;,
    name: &#39;formlayout&#39;,
    meta: {
        breadcrumb: [&#39;UI Kit&#39;, &#39;Form Layout&#39;]
    },
    component: () =&gt; import(&#39;@/views/uikit/FormLayout.vue&#39;)
},</code></pre><div class="font-semibold text-xl mb-4" data-v-dd66dad9>Learn More</div><p class="text-lg mb-4" data-v-dd66dad9>To learn more about how PrimeVue templates are implemented, visit the Sakai open source repository, Atlantis utilizes a similar structure as Sakai.</p>`,20),e("div",{class:"video-container mb-4"},[e("iframe",{class:"video",width:"560",height:"315",src:"https://www.youtube.com/embed/Ni_Yecfxv_g?si=11QMilH9sf06Xwi5",frameborder:"0",allowfullscreen:""})],-1),d('<div class="font-semibold text-xl mb-4" data-v-dd66dad9>Tailwind CSS</div><p class="text-lg mb-4" data-v-dd66dad9>The demo pages are developed using Tailwind CSS along with tailwind-primeui plugin, whereas the core application shell mainly uses custom CSS.</p><div class="font-semibold text-xl mb-4" data-v-dd66dad9>Variables</div><p class="text-lg mb-4" data-v-dd66dad9> CSS variables used in the template derive their values from the PrimeVue styled mode presets, use the files under <span class="bg-highlight px-2 py-1 rounded-border not-italic text-base" data-v-dd66dad9>src/assets/layout/variables</span> to customize according to your requirements. </p>',4)]))}const u=t(o,[["render",l],["__scopeId","data-v-dd66dad9"]]);export{u as default};
